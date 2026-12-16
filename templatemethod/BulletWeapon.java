package templatemethod;

import bridge.Player;
import prototype.Bullet;
import strategy.WeaponStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

public abstract class BulletWeapon implements WeaponStrategy {

    public static final double BULLET_SPEED = 9;

    private final Bullet prototype = new Bullet(0, 0, 0, 0, BULLET_SPEED, 0);

    @Override public final Bullet bulletPrototype() { return prototype; }

    @Override public final List<Bullet> fire(Player player, double aim, LongSupplier bulletIds) {
        double[] angles = shotAngles(aim);
        List<Bullet> shot = new ArrayList<>(angles.length);
        for (double angle : angles) shot.add(bullet(player, angle, bulletIds));
        checkShot(shot);
        afterShot(player, shot);
        return List.copyOf(shot);
    }

    protected abstract double[] shotAngles(double aim);

    protected void afterShot(Player player, List<Bullet> shot) {}

    private void checkShot(List<Bullet> shot) {
        if (shot.size() != bulletCount())
            throw new IllegalStateException(getClass().getSimpleName() + " produced " + shot.size()
                    + " bullet(s) but declares " + bulletCount());
    }
}
