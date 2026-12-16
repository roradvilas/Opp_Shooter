package visitor;

import bridge.Player;
import game.Loot;
import prototype.Bullet;


public interface GameObjectVisitor {
    void visitPlayer(Player player);
    void visitBullet(Bullet bullet);
    void visitLoot(Loot loot);
}
