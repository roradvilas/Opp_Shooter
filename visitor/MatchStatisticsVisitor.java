package visitor;

import bridge.Player;
import game.Loot;
import game.LootType;
import prototype.Bullet;

import java.util.EnumMap;
import java.util.Map;

/**
 * Concrete visitor: adds up a summary of the match (players and their health and ammo, bullets in flight
 * and the damage they carry, loot on the ground by type). {@code facade.GameFacade} logs it periodically.
 */
public final class MatchStatisticsVisitor implements GameObjectVisitor {
    private int players, alivePlayers, totalHealth, totalMaxHealth, totalAmmo;
    private int bullets, damageInFlight;
    private final Map<LootType, Integer> loot = new EnumMap<>(LootType.class);

    @Override public void visitPlayer(Player p) {
        players++;
        if (p.health > 0) alivePlayers++;
        totalHealth += p.health;
        totalMaxHealth += p.maxHealth;
        totalAmmo += p.ammo;
    }

    @Override public void visitBullet(Bullet b) {
        if (!b.alive) return;
        bullets++;
        damageInFlight += b.effectiveDamage();
    }

    @Override public void visitLoot(Loot l) {
        loot.merge(l.type(), 1, Integer::sum);
    }

    public int players() { return players; }
    public int alivePlayers() { return alivePlayers; }
    public int totalHealth() { return totalHealth; }
    public int totalAmmo() { return totalAmmo; }
    public int bullets() { return bullets; }
    public int damageInFlight() { return damageInFlight; }
    public int loot(LootType type) { return loot.getOrDefault(type, 0); }

    public String summary() {
        StringBuilder lootText = new StringBuilder();
        for (LootType type : LootType.values())
            lootText.append(lootText.isEmpty() ? "" : ", ").append(type.name()).append('=').append(loot(type));
        return "Match: " + alivePlayers + "/" + players + " players alive, HP " + totalHealth + "/" + totalMaxHealth
                + ", ammo " + totalAmmo + "; " + bullets + " bullet(s) in flight carrying " + damageInFlight
                + " damage; loot on the ground: " + lootText;
    }
}
