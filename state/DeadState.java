package state;

import bridge.Player;

/**
 * Final state: the body stays in the world for {@value #BODY_MILLIS} ms, ignoring input and bullets, and then the
 * server removes it (see {@link #isBodyExpired}). There is no transition out: respawning creates a new player.
 */
public final class DeadState implements PlayerState {
    public static final long BODY_MILLIS = 2000;
    public static final DeadState INSTANCE = new DeadState();

    private DeadState() {}

    /** Whether the dead player's body has stayed long enough to be removed. */
    public static boolean isBodyExpired(Player player, long now) {
        return player.getState() == INSTANCE && player.timeInState(now) >= BODY_MILLIS;
    }

    @Override public PlayerStateType type() { return PlayerStateType.DEAD; }
    @Override public boolean acceptsInput() { return false; }
    @Override public boolean canShoot() { return false; }
    @Override public boolean canTakeDamage() { return false; }
    /** Bullets fly through a dead body. */
    @Override public boolean blocksBullets() { return false; }
    @Override public double speedMultiplier() { return 0; }
    @Override public void onTick(Player player, long now) {}
    @Override public void onHealthChanged(Player player) {}
}
