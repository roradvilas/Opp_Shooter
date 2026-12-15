package proxy;

import bridge.ArmorType;
import bridge.Player;
import bridge.PlayerType;
import facade.PlayerInput;
import strategy.WeaponType;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Virtual proxy (delayed creation): stands in for a game that is not built yet. The real game, with its
 * generated world, is created on the first call that needs it.
 * shortcut: not thread-safe on the first call; add synchronized to real() before sharing it between threads.
 */
public final class LazyGameProxy implements GameService {
    private final Supplier<? extends GameService> creator;
    private GameService real;

    public LazyGameProxy(Supplier<? extends GameService> creator) { this.creator = Objects.requireNonNull(creator); }

    public boolean isCreated() { return real != null; }

    private GameService real() {
        if (real == null) real = creator.get();
        return real;
    }

    @Override public long worldSeed() { return real().worldSeed(); }
    @Override public boolean hasPlayer(int id) { return real().hasPlayer(id); }
    @Override public Player spawn(int id, PlayerType type, WeaponType weapon, ArmorType armor) {
        return real().spawn(id, type, weapon, armor);
    }
    @Override public void applyInput(int id, PlayerInput input, long now) { real().applyInput(id, input, now); }
    @Override public void remove(int id) { real().remove(id); }
}
