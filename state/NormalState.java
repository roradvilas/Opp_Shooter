package state;

import bridge.Player;

/** A healthy player: everything allowed, full speed. */
public final class NormalState implements PlayerState {
    public static final NormalState INSTANCE = new NormalState();

    private NormalState() {}

    @Override public PlayerStateType type() { return PlayerStateType.NORMAL; }
    @Override public boolean acceptsInput() { return true; }
    @Override public boolean canShoot() { return true; }
    @Override public boolean canTakeDamage() { return true; }
    @Override public boolean blocksBullets() { return true; }
    @Override public double speedMultiplier() { return 1.0; }
    @Override public void onTick(Player player, long now) {}

    @Override public void onHealthChanged(Player player) {
        if (player.health == 0) player.setState(DeadState.INSTANCE);
        else if (WoundedState.isWounded(player)) player.setState(WoundedState.INSTANCE);
    }
}
