package state;

import bridge.Player;

/**
 * State: the behaviour of a {@link Player} that depends on what the player currently is (just spawned,
 * healthy, wounded, dead). {@code Player} is the context: it holds one state object and delegates these
 * questions to it, so the same call answers differently in each state instead of going through if-else checks.
 *
 * <p>The interface holds only the operations whose behaviour differs between states. The states decide the
 * transitions themselves ({@link #onTick}, {@link #onHealthChanged}) by handing the context the next state.
 * States keep no data of their own: the context passes itself in, and keeps the time the state was entered,
 * so every concrete state is one shared instance.
 */
public interface PlayerState {
    PlayerStateType type();

    /** Whether the player's input (moving, aiming, switching movement, picking up loot) is applied at all. */
    boolean acceptsInput();

    boolean canShoot();

    boolean canTakeDamage();

    /** Whether a bullet that reaches the player stops there (even if it does no damage) or flies on through. */
    boolean blocksBullets();

    /** Multiplies the player's movement speed. */
    double speedMultiplier();

    /** Called once per server tick; time-based transitions happen here. */
    void onTick(Player player, long now);

    /** Called after the player's health changed (damage or a health pickup); health-based transitions happen here. */
    void onHealthChanged(Player player);
}
