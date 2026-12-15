package chain;

import bridge.Player;
import decorator.DamageBoostDecorator;
import decorator.WeaponDecorator;
import game.LootType;
import observer.PlayerEvent;

/** Red box: wraps the weapon in a {@link DamageBoostDecorator}. Refused if the weapon already has one. */
public final class DamageBoostLootHandler extends LootHandler {
    @Override protected boolean handles(LootType type) { return type == LootType.DAMAGE_BOOST; }

    @Override protected boolean apply(Player player) {
        if (WeaponDecorator.isApplied(player.getWeapon(), DamageBoostDecorator.class)) return false;
        player.equipWeapon(player.weaponType, new DamageBoostDecorator(player.getWeapon()));
        player.notifyObservers(new PlayerEvent(player.id, PlayerEvent.Type.POWERUP, 0));
        return true;
    }
}
