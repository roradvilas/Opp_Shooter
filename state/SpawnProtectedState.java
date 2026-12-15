package state;

import bridge.Player;

/** The first seconds after spawning: the player cannot be hurt, and cannot shoot either. */
public final class SpawnProtectedState implements PlayerState {
    public static final long DURATION_MILLIS = 3000;
    public static final SpawnProtectedState INSTANCE = new SpawnProtectedState();

    private SpawnProtectedState() {}

    @Override public PlayerStateType type() { return PlayerStateType.SPAWN_PROTECTED; }
    @Override public boolean acceptsInput() { return true; }
    @Override public boolean canShoot() { return false; }
    @Override public boolean canTakeDamage() { return false; }
    /** Bullets still stop on a protected player; they just do no harm. */
    @Override public boolean blocksBullets() { return true; }
    @Override public double speedMultiplier() { return 1.0; }

    @Override public void onTick(Player player, long now) {
        if (player.timeInState(now) >= DURATION_MILLIS) player.setState(NormalState.INSTANCE);
    }

    /** Health cannot drop while protected, and spawning starts at full health, so nothing to do. */
    @Override public void onHealthChanged(Player player) {}
}
