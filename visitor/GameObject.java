package visitor;

/**
 * Visitor element: a game object that can be visited. {@code bridge.Player}, {@code prototype.Bullet} and
 * {@code game.Loot} implement it. Each {@code accept} calls the visitor method for its own class (double
 * dispatch), so a new operation over all game objects is a new visitor, not a change to these classes.
 */
public interface GameObject {
    void accept(GameObjectVisitor visitor);
}
