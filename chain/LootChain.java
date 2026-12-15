package chain;

/** Builds the loot pickup chain in one place, so it is configured the same way everywhere. */
public final class LootChain {
    private LootChain() {}

    /** Ammo → Health → Rapid fire → Damage boost → Shield, one successor each; returns the first handler. */
    public static LootHandler standard() {
        LootHandler ammo = new AmmoLootHandler();
        LootHandler health = new HealthLootHandler();
        LootHandler rapidFire = new RapidFireLootHandler();
        LootHandler damageBoost = new DamageBoostLootHandler();
        LootHandler shield = new ShieldLootHandler();
        ammo.addSuccessor(health);
        health.addSuccessor(rapidFire);
        rapidFire.addSuccessor(damageBoost);
        damageBoost.addSuccessor(shield);
        return ammo;
    }
}
