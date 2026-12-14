package templatemethod;

import bridge.Player;
import prototype.Bullet;
import strategy.WeaponStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * Template Method: the fixed algorithm of firing a bullet weapon. {@link #fire} is {@code final}, so
 * every bullet weapon goes through the same steps in the same order; the concrete, {@code final}
 * weapons ({@code strategy.Pistol}, {@code strategy.AssaultRifle}, {@code strategy.Shotgun}) only
 * supply the steps that differ.
 *
 * <pre>
 * fire(player, aim, ids)                    template method (final)
 *   1. shotAngles(aim)                      primitive operation (abstract): one direction per bullet
 *   2. bullet(player, angle, ids)           common step: copy the prototype for every direction
 *   3. checkShot(shot)                      common step (final): bullet count must match bulletCount()
 *   4. afterShot(player, shot)              hook (empty by default)
 * </pre>
 *
 * {@link #shootingDelay()} and {@link #bulletCount()} are the other two primitive operations, inherited
 * from {@link WeaponStrategy} and left abstract here.
 */
public abstract class BulletWeapon implements WeaponStrategy {
    /** Speed (pixels per tick) of the bullets of every weapon built on this template. */
    public static final double BULLET_SPEED = 9;

    private final Bullet prototype = new Bullet(0, 0, 0, 0, BULLET_SPEED, 0);

    @Override public final Bullet bulletPrototype() { return prototype; }

    /** The template method. Subclasses cannot override it, only the steps it calls. */
    @Override public final List<Bullet> fire(Player player, double aim, LongSupplier bulletIds) {
        double[] angles = shotAngles(aim);
        List<Bullet> shot = new ArrayList<>(angles.length);
        for (double angle : angles) shot.add(bullet(player, angle, bulletIds));
        checkShot(shot);
        afterShot(player, shot);
        return List.copyOf(shot);
    }

    /** Primitive operation: the direction of every bullet of one shot, given the aim direction (radians). */
    protected abstract double[] shotAngles(double aim);

    /** Hook: called with the finished shot. Does nothing unless a weapon overrides it. */
    protected void afterShot(Player player, List<Bullet> shot) {}

    private void checkShot(List<Bullet> shot) {
        if (shot.size() != bulletCount())
            throw new IllegalStateException(getClass().getSimpleName() + " produced " + shot.size()
                    + " bullet(s) but declares " + bulletCount());
    }
}
