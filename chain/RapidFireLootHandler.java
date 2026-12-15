package chain;

import bridge.Player;
import decorator.RapidFireDecorator;
import decorator.WeaponDecorator;
import game.LootType;
import observer.PlayerEvent;

/** Blue box: wraps the weapon in a {@link RapidFireDecorator}. Refused if the weapon already has one. */
public final class RapidFireLootHandler extends LootHandler {
    @Override protected boolean handles(LootType type) { return type == LootType.RAPID_FIRE; }

    @Override protected boolean apply(Player player) {
        if (WeaponDecorator.isApplied(player.getWeapon(), RapidFireDecorator.class)) return false;
        player.equipWeapon(player.weaponType, new RapidFireDecorator(player.getWeapon()));
        player.notifyObservers(new PlayerEvent(player.id, PlayerEvent.Type.POWERUP, 0));
        return true;
    }
}
