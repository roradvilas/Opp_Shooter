package chain;

import bridge.Player;
import game.LootType;
import observer.PlayerEvent;

/** Cyan box: gives shield points that absorb damage before armor and health. Refused while a shield is still up. */
public final class ShieldLootHandler extends LootHandler {
    @Override protected boolean handles(LootType type) { return type == LootType.SHIELD; }

    @Override protected boolean apply(Player player) {
        if (player.shield > 0) return false;
        player.shield = LootType.SHIELD.amount();
        player.notifyObservers(new PlayerEvent(player.id, PlayerEvent.Type.SHIELD_COLLECTED, player.shield));
        return true;
    }
}
