package composite;

import bridge.Player;
import bridge.PlayerType;
import game.BotController;

import java.util.List;

/** Composite leaf: one bot, spawned as the given class. */
public record Bot(int id, PlayerType type) implements BotUnit {
    @Override public List<Integer> ids() { return List.of(id); }

    @Override public void update(BotController bots, long now, Player target) {
        bots.drive(id, type, target, now);
    }
}
