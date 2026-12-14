package visitor;

import bridge.Player;
import game.Loot;
import prototype.Bullet;

/**
 * Visitor: one operation over every kind of game object. Concrete visitors:
 * {@link StateEncoderVisitor} (STATE protocol message), {@link MatchStatisticsVisitor} (match summary for the
 * server log) and {@link NearestTargetVisitor} (target selection for bots).
 */
public interface GameObjectVisitor {
    void visitPlayer(Player player);
    void visitBullet(Bullet bullet);
    void visitLoot(Loot loot);
}
