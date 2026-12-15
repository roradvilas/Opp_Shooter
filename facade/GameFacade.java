package facade;

import abstractfactory.AbstractFactory;
import bridge.ArmorType;
import bridge.Player;
import bridge.PlayerType;
import command.CommandInvoker;
import command.MoveCommand;
import command.ShootCommand;
import command.SwitchMovementCommand;
import game.Loot;
import game.World;
import game.WorldGenerator;
import iterator.GameIterator;
import iterator.ListIndexIterator;
import iterator.PlayerMapIterator;
import observer.PlayerEvent;
import prototype.Bullet;
import proxy.GameService;
import singleton.Logger;
import state.DeadState;
import strategy.WeaponType;
import visitor.GameObjectVisitor;
import visitor.MatchStatisticsVisitor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Facade over the game simulation. The server talks only to these few methods and never touches
 * the world, bullets, loot, factories, builders or per-player command history directly.
 * Callers must not use it from several threads at once without their own lock (GameServer serializes access).
 */
public final class GameFacade implements GameService {
    private static final long LOOT_SPAWN_INTERVAL = 5000;
    /** How often the match summary from {@link MatchStatisticsVisitor} is written to the log. */
    private static final long STATISTICS_INTERVAL = 30000;
    /** How many of a player's most recent commands are undone when a packet is flagged as invalid. */
    private static final int INVALID_PACKET_UNDO_COUNT = 20;

    private final AbstractFactory factory;
    private final double invalidMoveChance;
    private final World world = new WorldGenerator().generate();
    private final Map<Integer, Player> players = new ConcurrentHashMap<>();
    private final Map<Integer, CommandInvoker> invokers = new ConcurrentHashMap<>();
    private final List<Bullet> bullets = Collections.synchronizedList(new ArrayList<>());
    private final Random random = new Random();
    private long nextBulletId = 1;
    private long nextLootSpawnAt = -1;
    private long nextStatisticsAt = -1;
    private int lastSpawnedId;

    public GameFacade(AbstractFactory factory) {
        this(factory, 0);
    }

    /**
     * @param invalidMoveChance chance per executed move that it is flagged as an invalid packet and the player's
     *                          last {@value #INVALID_PACKET_UNDO_COUNT} commands are undone (0 disables it;
     *                          training mode uses it to exercise the undo command)
     */
    public GameFacade(AbstractFactory factory, double invalidMoveChance) {
        if (invalidMoveChance < 0 || invalidMoveChance > 1)
            throw new IllegalArgumentException("Invalid move chance must be between 0 and 1");
        this.factory = Objects.requireNonNull(factory);
        this.invalidMoveChance = invalidMoveChance;
    }

    public long worldSeed() { return world.getSeed(); }

    public synchronized boolean hasPlayer(int id) { return players.containsKey(id); }

    /** Creates a player of the given class at a free random position; the factory builds and equips it. */
    public synchronized Player spawn(int id, PlayerType type, WeaponType weapon, ArmorType armor) {
        Player player;
        for (;;) {
            double x = 80 + random.nextInt(world.getWidth() - 160);
            double y = 80 + random.nextInt(world.getHeight() - 160);
            player = factory.create(type, id, x, y, weapon, armor);
            if (!world.collidesWithWall(x, y, player.radius)) break;
        }
        players.put(id, player);
        invokers.put(id, new CommandInvoker());
        lastSpawnedId = Math.max(lastSpawnedId, id);
        Logger.getInstance().log("Player " + id + " spawned as " + player.getClass().getSimpleName()
                + " with " + player.weaponType + " and " + armor);
        return player;
    }

    /** Runs one tick of a player's held input: switches (only on change), movement, aiming, shooting, pickups. */
    public synchronized void applyInput(int id, PlayerInput input, long now) {
        Player p = players.get(id);
        CommandInvoker invoker = invokers.get(id);
        if (p == null || !p.getState().acceptsInput()) return;

        if (input.movement() != p.getMovementType()) invoker.run(new SwitchMovementCommand(p, input.movement()));
        if (input.w() || input.s() || input.a() || input.d()) {
            invoker.run(new MoveCommand(p, input.w(), input.s(), input.a(), input.d(), world, now));
            if (invalidMoveChance > 0 && random.nextDouble() < invalidMoveChance) rejectMove(p, invoker);
        }
        p.aim(input.mouseX(), input.mouseY());
        if (input.shoot() && p.canShoot(now))
            invoker.run(new ShootCommand(p, () -> nextBulletId++, input.mouseX(), input.mouseY(), now, bullets));
        collectLoot(p);
    }

    /**
     * Updates every player's state, removes dead bodies that have stayed long enough, spawns timed loot and
     * advances bullets. Returns the ids of the players removed this tick (their death is over).
     */
    public synchronized List<Integer> tick(long now) {
        List<Integer> killed = new ArrayList<>();
        GameIterator<Player> stateIterator = new PlayerMapIterator(players);
        while (stateIterator.hasNext()) {
            Player p = stateIterator.next();
            p.update(now);
            if (DeadState.isBodyExpired(p, now)) killed.add(p.id);
        }
        for (int id : killed) remove(id);

        if (nextLootSpawnAt < 0) nextLootSpawnAt = now + LOOT_SPAWN_INTERVAL;
        if (now >= nextLootSpawnAt) {
            world.spawnLoot(random);
            nextLootSpawnAt = now + LOOT_SPAWN_INTERVAL;
        }

        synchronized (bullets) {
            GameIterator<Bullet> bulletIterator = new ListIndexIterator<>(bullets);
            GameIterator<Player> playerIterator = new PlayerMapIterator(players);
            while (bulletIterator.hasNext()) {
                Bullet b = bulletIterator.next();
                if (!b.alive) continue;
                b.update(world);
                if (!b.alive) continue;

                playerIterator.reset();
                while (playerIterator.hasNext()) {
                    Player p = playerIterator.next();
                    // The player's state decides whether the bullet stops here (and whether it does damage).
                    if (p.id == b.ownerId || !p.getState().blocksBullets()) continue;
                    if (Math.hypot(p.x - b.x, p.y - b.y) < p.radius + 5) {
                        p.damage(b.effectiveDamage());
                        b.alive = false;
                        if (p.isDead())
                            Logger.getInstance().log("Player " + p.id + " was killed by player " + b.ownerId);
                        break;
                    }
                }
            }
            bullets.removeIf(b -> !b.alive);
        }

        if (nextStatisticsAt < 0) nextStatisticsAt = now + STATISTICS_INTERVAL;
        if (now >= nextStatisticsAt) {
            Logger.getInstance().log(statistics().summary());
            nextStatisticsAt = now + STATISTICS_INTERVAL;
        }
        return killed;
    }

    /**
     * Visitor object structure: lets the visitor visit every player, bullet and pickup. Each collection is
     * walked with the iterator for its own data structure (hash map, list, list).
     */
    public synchronized void visit(GameObjectVisitor visitor) {
        GameIterator<Player> playerIterator = new PlayerMapIterator(players);
        while (playerIterator.hasNext()) playerIterator.next().accept(visitor);
        synchronized (bullets) {
            GameIterator<Bullet> bulletIterator = new ListIndexIterator<>(bullets);
            while (bulletIterator.hasNext()) bulletIterator.next().accept(visitor);
        }
        synchronized (world.getLoot()) {
            GameIterator<Loot> lootIterator = new ListIndexIterator<>(world.getLoot());
            while (lootIterator.hasNext()) lootIterator.next().accept(visitor);
        }
    }

    /** A summary of the match right now, gathered by a {@link MatchStatisticsVisitor}. */
    public synchronized MatchStatisticsVisitor statistics() {
        MatchStatisticsVisitor statistics = new MatchStatisticsVisitor();
        visit(statistics);
        return statistics;
    }

    /** Removes a player (disconnect or death), unsubscribing observers first. Unknown ids are ignored. */
    public synchronized void remove(int id) {
        Player player = players.get(id);
        if (player != null) {
            player.removeAllObservers();
            players.remove(id);
        }
        invokers.remove(id);
    }

    /** A snapshot of the players currently in the match, for callers that need positions (bots). */
    public synchronized List<Player> players() { return new ArrayList<>(players.values()); }

    /** The STATE protocol message describing every player, bullet and pickup. */
    public synchronized String stateMessage() {
        List<Bullet> bulletSnapshot;
        synchronized (bullets) { bulletSnapshot = new ArrayList<>(bullets); }
        List<Loot> lootSnapshot;
        synchronized (world.getLoot()) { lootSnapshot = new ArrayList<>(world.getLoot()); }
        return Protocol.state(lastSpawnedId, players.values(), bulletSnapshot, lootSnapshot);
    }

    /** The move just run is flagged as an invalid packet: roll back recent commands and tell the observers why. */
    private void rejectMove(Player p, CommandInvoker invoker) {
        List<String> undone = invoker.undo(INVALID_PACKET_UNDO_COUNT);
        Logger.getInstance().log("Invalid packet from player " + p.id + ": undid " + undone.size() + " command(s)");
        p.notifyObservers(new PlayerEvent(p.id, PlayerEvent.Type.UNDO_COMPLETED, undone.size()));
    }

    private void collectLoot(Player p) {
        synchronized (world.getLoot()) {
            for (int i = world.getLoot().size() - 1; i >= 0; i--) {
                Loot q = world.getLoot().get(i);
                if (Math.hypot(p.x - q.x(), p.y - q.y()) < 28 && p.collectLoot(q.type())) {
                    world.getLoot().remove(i);
                }
            }
        }
    }
}
