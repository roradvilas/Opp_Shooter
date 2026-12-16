package visitor;

public interface GameObject {
    void accept(GameObjectVisitor visitor);
}
