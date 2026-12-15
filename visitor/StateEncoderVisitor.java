package visitor;

import bridge.Player;
import game.Loot;
import prototype.Bullet;

/**
 * Concrete visitor: encodes every visited object into its section of the
 * {@code STATE|lastId|players|bullets|loot} message. {@code facade.Protocol.state} drives it.
 */
public final class StateEncoderVisitor implements GameObjectVisitor {
    private final StringBuilder players = new StringBuilder();
    private final StringBuilder bullets = new StringBuilder();
    private final StringBuilder loot = new StringBuilder();

    @Override public void visitPlayer(Player p) {
        separate(players).append(p.id).append(',').append(Math.round(p.x)).append(',')
                .append(Math.round(p.y)).append(',').append(p.health).append(',')
                .append(p.ammo).append(',').append(p.loot).append(',')
                .append(p.type.name()).append(',').append(p.maxHealth).append(',')
                .append(p.angle).append(',').append(p.weaponType.name()).append(',')
                .append(p.getArmor().type().name()).append(',').append(p.getArmor().durability()).append(',')
                .append(p.getArmor().maxDurability()).append(',').append(p.shield).append(',')
                .append(p.getState().type().name());
    }

    @Override public void visitBullet(Bullet b) {
        separate(bullets).append(b.id).append(',').append(Math.round(b.x)).append(',').append(Math.round(b.y));
    }

    @Override public void visitLoot(Loot l) {
        separate(loot).append(l.x()).append(',').append(l.y()).append(',').append(l.type().name());
    }

    /** The finished message for everything visited so far. */
    public String message(int lastSpawnedId) {
        return "STATE|" + lastSpawnedId + "|" + players + "|" + bullets + "|" + loot;
    }

    private static StringBuilder separate(StringBuilder section) {
        return section.isEmpty() ? section : section.append(';');
    }
}
