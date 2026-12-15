package chain;

import bridge.Player;
import game.LootType;
import observer.PlayerEvent;

/** Green cross: restores health up to the maximum. Refused at full health. */
public final class HealthLootHandler extends LootHandler {
    @Override protected boolean handles(LootType type) { return type == LootType.HEALTH; }

    @Override protected boolean apply(Player player) {
        if (player.health >= player.maxHealth) return false;
        int restored = Math.min(LootType.HEALTH.amount(), player.maxHealth - player.health);
        player.health += restored;
        player.notifyObservers(new PlayerEvent(player.id, PlayerEvent.Type.HEALTH_COLLECTED, restored));
        return true;
    }
}
