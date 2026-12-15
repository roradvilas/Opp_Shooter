package composite;

import bridge.Player;
import game.BotController;

import java.util.List;

/**
 * Composite component: a single bot or a squad of bots, controlled the same way. Only the operations that make
 * sense for both are here (safety over transparency): {@code add}/{@code remove} exist only on {@link BotSquad}.
 */
public interface BotUnit {
    /** Ids of every bot in this unit. */
    List<Integer> ids();

    /** One tick of play; {@code target} is the player to chase, or null to let the unit pick its own. */
    void update(BotController bots, long now, Player target);
}
