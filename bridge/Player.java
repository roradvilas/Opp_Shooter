package bridge;

import chain.LootChain;
import chain.LootHandler;
import game.LootType;
import game.World;
import memento.PlayerMemento;
import observer.PlayerEvent;
import observer.PlayerObserver;
import observer.PlayerSubject;
import prototype.Bullet;
import singleton.Logger;
import state.DeadState;
import state.PlayerState;
import state.SpawnProtectedState;
import strategy.MovementStrategy;
import strategy.MovementType;
import strategy.Walk;
import strategy.WeaponStrategy;
import strategy.WeaponType;
import visitor.GameObject;
import visitor.GameObjectVisitor;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.LongSupplier;

public class Player implements PlayerSubject, GameObject {
    /** Chain of Responsibility: every pickup goes through this chain. Its handlers keep no data, so it is shared. */
    private static final LootHandler LOOT_CHAIN = LootChain.standard();

    public final int id;
    public double x, y;
    public int radius = 16;
    public final PlayerType type;
    public final int maxHealth;
    public final double speed;
    public long dashUntil, nextDashAt;
    private MovementType movementType = MovementType.WALK;
    private MovementStrategy movement = new Walk();
    public int health, ammo = 60, loot = 0;
    /** Shield points from a SHIELD pickup; they absorb damage before armor and health. */
    public int shield = 0;
    public long lastShot = 0;
    public double angle;
    public WeaponType weaponType = WeaponType.ASSAULT_RIFLE;
    private WeaponStrategy weapon = weaponType.createStrategy();
    private Armor armor = new NoArmor();
    private final List<PlayerObserver> observers = new CopyOnWriteArrayList<>();
    /** State: what the player is right now; a new player starts protected. */
    private PlayerState state = SpawnProtectedState.INSTANCE;
    /** When the current state was entered; -1 until the first {@link #update} after a change. */
    private long stateSince = -1;

    @Override public void addObserver(PlayerObserver observer) { observers.add(Objects.requireNonNull(observer)); }
    @Override public void removeObserver(PlayerObserver observer) { observers.remove(observer); }
    /** Removes each registered observer through the normal unsubscribe operation. */
    @Override public void removeAllObservers() {
        for (PlayerObserver observer : observers) removeObserver(observer);
    }

    @Override public void notifyObservers(PlayerEvent event) {
        for (PlayerObserver observer : observers) observer.onPlayerEvent(event);
    }

    private void publish(PlayerEvent.Type type, int amount) {
        notifyObservers(new PlayerEvent(id, type, amount));
    }

    @Override public void accept(GameObjectVisitor visitor) { visitor.visitPlayer(this); }

    public PlayerState getState() { return state; }

    /** Changes the state; called by the states themselves when they decide a transition. */
    public void setState(PlayerState next) {
        Objects.requireNonNull(next);
        if (next == state) return;
        Logger.getInstance().log("Player " + id + " state " + state.type() + " -> " + next.type());
        state = next;
        stateSince = -1;
    }

    /** How long the player has been in its current state. */
    public long timeInState(long now) { return stateSince < 0 ? 0 : now - stateSince; }

    public boolean isDead() { return state == DeadState.INSTANCE; }

    /** One server tick: starts the clock of a newly entered state and lets the state make time-based transitions. */
    public void update(long now) {
        if (stateSince < 0) stateSince = now;
        state.onTick(this, now);
    }

    public Armor getArmor() { return armor; }
    public void setArmor(Armor armor) { this.armor = Objects.requireNonNull(armor); }

    /**
     * Refined-abstraction hook: how much of the armor's {@link Armor#speedPenalty()} this player class feels
     * (1.0 = fully). Each subclass decides, so player class and armor vary independently.
     */
    protected double armorEncumbrance() { return 1.0; }

    /** Base speed reduced by the worn armor, scaled by this class's encumbrance. */
    public double effectiveSpeed() { return speed * (1 - armor.speedPenalty() * armorEncumbrance()); }

    public Player(int id, double x, double y) {
        this(id, x, y, PlayerType.NORMAL, 100, 3.2);
    }

    protected Player(int id, double x, double y, PlayerType type, int maxHealth, double speed) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.type = type;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.speed = speed;
    }

    public void move(boolean w, boolean s, boolean a, boolean d, World world) {
        move(w, s, a, d, world, System.currentTimeMillis());
    }

    public void move(boolean w, boolean s, boolean a, boolean d, World world, long now) {
        double dx = (d ? 1 : 0) - (a ? 1 : 0);
        double dy = (s ? 1 : 0) - (w ? 1 : 0);
        if (dx == 0 && dy == 0) return;

        double movementSpeed = effectiveSpeed() * movement.speedMultiplier(this, now, true) * state.speedMultiplier();
        if (movementSpeed <= 0) return;

        double len = Math.sqrt(dx * dx + dy * dy);
        dx = dx / len * movementSpeed;
        dy = dy / len * movementSpeed;

        // Small steps prevent faster players from skipping walls and allow wall sliding.
        int steps = (int)Math.ceil(movementSpeed);
        for (int i = 0; i < steps; i++) {
            if (!world.collidesWithWall(x + dx / steps, y, radius)) x += dx / steps;
            if (!world.collidesWithWall(x, y + dy / steps, radius)) y += dy / steps;
        }
    }

    public MovementType getMovementType() { return movementType; }
    public MovementStrategy getMovement() { return movement; }
    public void setMovement(MovementType type) {
        Objects.requireNonNull(type);
        if (movementType != type) equipMovement(type, type.createStrategy());
    }

    public void equipMovement(MovementType type, MovementStrategy strategy) {
        movementType = Objects.requireNonNull(type);
        movement = Objects.requireNonNull(strategy);
    }

    public boolean canShoot(long now) {
        return state.canShoot() && ammo >= weapon.bulletCount() && now - lastShot >= weapon.shootingDelay();
    }

    public WeaponStrategy getWeapon() { return weapon; }

    public void equipWeapon(WeaponType type, WeaponStrategy strategy) {
        weaponType = Objects.requireNonNull(type);
        weapon = Objects.requireNonNull(strategy);
    }

    public void aim(double targetX, double targetY) {
        if (targetX != x || targetY != y) angle = Math.atan2(targetY - y, targetX - x);
    }

    public List<Bullet> shoot(LongSupplier bulletIds, double targetX, double targetY, long now) {
        double dx = targetX - x, dy = targetY - y;
        if (!canShoot(now) || (dx == 0 && dy == 0)) return List.of();
        aim(targetX, targetY);
        List<Bullet> shot = weapon.fire(this, angle, bulletIds);
        lastShot = now;
        ammo -= shot.size();
        if (ammo == 0) publish(PlayerEvent.Type.AMMO_EMPTY, 0);
        return shot;
    }

    /**
     * Chain of Responsibility client: hands the pickup to the loot chain without knowing which handler takes it.
     * True if it was picked up, false if it stays on the ground.
     */
    public boolean collectLoot(LootType type) {
        Objects.requireNonNull(type);
        if (!state.acceptsInput() || !LOOT_CHAIN.handleRequest(this, type)) return false;
        loot++;
        state.onHealthChanged(this);
        return true;
    }

    /** The shield absorbs damage first, then the armor, then health; the state decides whether a hit counts at all. */
    public void damage(int amount) {
        if (amount <= 0 || !state.canTakeDamage()) return;
        if (shield > 0) {
            int blocked = Math.min(shield, amount);
            shield -= blocked;
            amount -= blocked;
            if (shield == 0) publish(PlayerEvent.Type.SHIELD_BROKEN, 0);
            else if (amount == 0) publish(PlayerEvent.Type.SHIELD_HIT, blocked);
            if (amount == 0) return;
        }
        boolean wasBroken = armor.isBroken();
        int taken = armor.absorb(amount);
        armor.onHit(amount);
        int previous = health;
        health = Math.max(0, health - taken);
        state.onHealthChanged(this);
        publish(PlayerEvent.Type.DAMAGED, previous - health);
        if (!wasBroken && armor.isBroken()) publish(PlayerEvent.Type.ARMOR_BROKEN, 0);
        if (health == 0) publish(PlayerEvent.Type.DIED, 0);
    }

    // ---- Memento: Player is the originator ----

    /** Creates a memento of the position, for undoing a move. */
    public PlayerMemento savePosition() { return new PositionMemento(this, x, y); }

    /** Creates a memento of ammo and the time of the last shot, for undoing a shot. */
    public PlayerMemento saveShotState() { return new ShotMemento(this, ammo, lastShot); }

    /** Creates a memento of the movement mode and its strategy object, for undoing a movement switch. */
    public PlayerMemento saveMovement() { return new MovementMemento(this, movementType, movement); }

    /**
     * Restores the state a memento saved. The caretaker passes the narrow {@link PlayerMemento}; only here is it
     * cast to the wide interface and read. Only a memento this player created is accepted.
     */
    public void restore(PlayerMemento memento) {
        if (!(memento instanceof WideMemento wide) || wide.owner() != this)
            throw new IllegalArgumentException("Player " + id + " can only restore its own mementos");
        if (wide instanceof PositionMemento m) {
            x = m.x();
            y = m.y();
        } else if (wide instanceof ShotMemento m) {
            ammo = m.ammo();
            lastShot = m.lastShot();
        } else if (wide instanceof MovementMemento m) {
            equipMovement(m.type(), m.strategy());
        }
    }

    /**
     * Memento, wide interface: the saved values, readable only by the originator. It is private, so outside
     * {@code Player} the type cannot even be named, let alone cast to; everyone else sees the narrow
     * {@link PlayerMemento}.
     */
    private interface WideMemento extends PlayerMemento {
        /** The player that created this memento. */
        Player owner();
    }

    /** Memento of the position. A record: final fields with getters and no setters, so it never changes. */
    private record PositionMemento(Player owner, double x, double y) implements WideMemento {}

    /** Memento of ammo and the time of the last shot. */
    private record ShotMemento(Player owner, int ammo, long lastShot) implements WideMemento {}

    /** Memento of the movement mode and the strategy object. */
    private record MovementMemento(Player owner, MovementType type, MovementStrategy strategy) implements WideMemento {}
}
