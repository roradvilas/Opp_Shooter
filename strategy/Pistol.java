package strategy;

import templatemethod.BulletWeapon;

/** Template Method concrete class: one bullet straight along the aim, 40% of the rifle's fire rate. */
public final class Pistol extends BulletWeapon {
    @Override public int shootingDelay() { return (int)(ASSAULT_RIFLE_DELAY / 0.4); }
    @Override public int bulletCount() { return 1; }
    @Override protected double[] shotAngles(double aim) { return new double[]{aim}; }
}
