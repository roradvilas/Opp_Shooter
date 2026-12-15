package chain;

import bridge.Player;
import game.LootType;
import observer.PlayerEvent;

/** Gold box: adds ammo. Always accepted. */
public final class AmmoLootHandler extends LootHandler {
    @Override protected boolean handles(LootType type) { return type == LootType.AMMO; }

    @Override protected boolean apply(Player player) {
        player.ammo += LootType.AMMO.amount();
        player.notifyObservers(new PlayerEvent(player.id, PlayerEvent.Type.LOOT_COLLECTED, LootType.AMMO.amount()));
        return true;
    }
}
