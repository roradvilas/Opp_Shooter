package visitor;

import bridge.Player;
import game.Loot;
import prototype.Bullet;

import java.util.Objects;
import java.util.function.IntPredicate;

public final class NearestTargetVisitor implements GameObjectVisitor {
    private final Player seeker;
    private final IntPredicate excluded;
    private Player nearest;
    private double nearestDistance = Double.MAX_VALUE;

    public NearestTargetVisitor(Player seeker, IntPredicate excluded) {
        this.seeker = Objects.requireNonNull(seeker);
        this.excluded = Objects.requireNonNull(excluded);
    }

    @Override public void visitPlayer(Player p) {
        if (p.id == seeker.id || p.health <= 0 || excluded.test(p.id)) return;
        double distance = Math.hypot(p.x - seeker.x, p.y - seeker.y);
        if (distance < nearestDistance) {
            nearestDistance = distance;
            nearest = p;
        }
    }

    @Override public void visitBullet(Bullet bullet) {}

    @Override public void visitLoot(Loot loot) {}

    public Player nearest() { return nearest; }

    public double distance() { return nearestDistance; }
}
