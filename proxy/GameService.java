package proxy;

import bridge.ArmorType;
import bridge.Player;
import bridge.PlayerType;
import facade.PlayerInput;
import strategy.WeaponType;

/**
 * Proxy subject: the game operations a single network client may trigger. The real subject is
 * {@code facade.GameFacade}; {@link ClientGameProxy} stands in front of it for each connection.
 */
public interface GameService {
    long worldSeed();
    boolean hasPlayer(int id);
    /** The spawned player, or null if the spawn was refused. */
    Player spawn(int id, PlayerType type, WeaponType weapon, ArmorType armor);
    void applyInput(int id, PlayerInput input, long now);
    void remove(int id);
}
