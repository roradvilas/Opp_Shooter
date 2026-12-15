package state;

import bridge.Player;

/** Below {@value #THRESHOLD_PERCENT}% of maximum health: the player moves slower until healed. */
public final class WoundedState implements PlayerState {
    public static final int THRESHOLD_PERCENT = 30;
    public static final double SPEED_MULTIPLIER = 0.75;
    public static final WoundedState INSTANCE = new WoundedState();

    private WoundedState() {}

    static boolean isWounded(Player player) { return player.health * 100 < player.maxHealth * THRESHOLD_PERCENT; }

    @Override public PlayerStateType type() { return PlayerStateType.WOUNDED; }
    @Override public boolean acceptsInput() { return true; }
    @Override public boolean canShoot() { return true; }
    @Override public boolean canTakeDamage() { return true; }
    @Override public boolean blocksBullets() { return true; }
    @Override public double speedMultiplier() { return SPEED_MULTIPLIER; }
    @Override public void onTick(Player player, long now) {}

    @Override public void onHealthChanged(Player player) {
        if (player.health == 0) player.setState(DeadState.INSTANCE);
        else if (!isWounded(player)) player.setState(NormalState.INSTANCE);
    }
}
