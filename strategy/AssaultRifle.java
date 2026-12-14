package strategy;

import templatemethod.BulletWeapon;

/** Template Method concrete class: one bullet straight along the aim at the base fire rate. */
public final class AssaultRifle extends BulletWeapon {
    @Override public int shootingDelay() { return ASSAULT_RIFLE_DELAY; }
    @Override public int bulletCount() { return 1; }
    @Override protected double[] shotAngles(double aim) { return new double[]{aim}; }
}
