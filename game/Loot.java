package game;

import visitor.GameObject;
import visitor.GameObjectVisitor;

import java.util.Objects;

public record Loot(int x, int y, LootType type) implements GameObject {
    public Loot { Objects.requireNonNull(type); }

    @Override public void accept(GameObjectVisitor visitor) { visitor.visitLoot(this); }
}
