package strategy;

import templatemethod.BulletWeapon;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Template Method concrete class: a centre pellet and two side pellets, each side offset randomly by
 * 3-15 degrees from the aim, at 20% of the rifle's fire rate.
 */
public final class Shotgun extends BulletWeapon {
    @Override public int shootingDelay() { return (int)(ASSAULT_RIFLE_DELAY / 0.2); }
    @Override public int bulletCount() { return 3; }

    @Override protected double[] shotAngles(double aim) {
        double left = Math.toRadians(ThreadLocalRandom.current().nextDouble(3, 15));
        double right = Math.toRadians(ThreadLocalRandom.current().nextDouble(3, 15));
        return new double[]{aim - left, aim, aim + right};
    }
}
