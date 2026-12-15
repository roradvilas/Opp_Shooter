package proxy;

import bridge.ArmorType;
import bridge.Player;
import bridge.PlayerType;
import facade.PlayerInput;
import singleton.Logger;
import strategy.WeaponType;

import java.util.Objects;

/**
 * Protection proxy: one per network connection. It has the same interface as the real game, but lets the
 * connection act only on its own player and only spawn when that player is not alive. Refused calls are
 * logged and never reach the real subject.
 */
public final class ClientGameProxy implements GameService {
    private final int ownerId;
    private final GameService real;

    public ClientGameProxy(int ownerId, GameService real) {
        this.ownerId = ownerId;
        this.real = Objects.requireNonNull(real);
    }

    @Override public long worldSeed() { return real.worldSeed(); }

    @Override public boolean hasPlayer(int id) { return real.hasPlayer(id); }

    @Override public Player spawn(int id, PlayerType type, WeaponType weapon, ArmorType armor) {
        if (!owns(id, "spawn")) return null;
        if (real.hasPlayer(id)) {
            Logger.getInstance().log("Proxy: client " + ownerId + " tried to spawn while alive, refused");
            return null;
        }
        return real.spawn(id, type, weapon, armor);
    }

    @Override public void applyInput(int id, PlayerInput input, long now) {
        if (owns(id, "send input")) real.applyInput(id, input, now);
    }

    @Override public void remove(int id) {
        if (owns(id, "remove")) real.remove(id);
    }

    private boolean owns(int id, String action) {
        if (id == ownerId) return true;
        Logger.getInstance().log("Proxy: client " + ownerId + " tried to " + action + " player " + id + ", refused");
        return false;
    }
}
