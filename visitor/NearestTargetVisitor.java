package visitor;

import bridge.Player;
import game.Loot;
import prototype.Bullet;

import java.util.Objects;
import java.util.function.IntPredicate;

/**
 * Concrete visitor: finds the living player closest to a seeker, skipping the ids the caller excludes.
 * Bullets and loot are not targets, so their visits do nothing. {@code game.BotController} uses it to pick
 * the human each bot chases.
 */
public final class NearestTargetVisitor implements GameObjectVisitor {
    private final Player seeker;
    private final IntPredicate excluded;
    private Player nearest;
    private double nearestDistance = Double.MAX_VALUE;

    /** @param excluded ids that are never targets (for bots: every bot id); the seeker itself is always skipped */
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

    /** The closest target, or null if none was visited. */
    public Player nearest() { return nearest; }

    public double distance() { return nearestDistance; }
}
