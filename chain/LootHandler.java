package chain;

import bridge.Player;
import game.LootType;
import singleton.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Chain of Responsibility, handler: one link of the loot pickup chain. Each concrete handler is responsible for one
 * {@link LootType}. A pickup is passed on until the handler for its type takes it; that handler either applies it
 * (true, the loot is picked up) or refuses it (false, the loot stays on the ground).
 *
 * <p>Each handler has a list of successors, so handlers can form a tree; {@link LootChain} links them in a line
 * (one successor each), which is the list case of that structure.
 *
 * <p>{@link #handleRequest} is final and does the forwarding itself, so a concrete handler cannot forget to pass a
 * request on and break the chain; it only says which type it handles and what picking it up does.
 */
public abstract class LootHandler {
    private final List<LootHandler> successorsList = new ArrayList<>();

    public final void addSuccessor(LootHandler successor) {
        successorsList.add(Objects.requireNonNull(successor));
    }

    /**
     * Handles the pickup if it is this handler's type; otherwise offers it to the successors in order and stops at
     * the first that takes it. True if the loot was picked up; false if it was refused or no handler took it.
     */
    public final boolean handleRequest(Player player, LootType type) {
        if (handles(type)) return apply(player);
        for (LootHandler successor : successorsList)
            if (successor.handleRequest(player, type)) return true;
        if (successorsList.isEmpty())
            Logger.getInstance().log("No loot handler for " + type + " (end of chain at "
                    + getClass().getSimpleName() + "), the pickup stays on the ground");
        return false;
    }

    /** Whether this handler is responsible for loot of this type. */
    protected abstract boolean handles(LootType type);

    /** Applies the pickup to the player; false refuses it. */
    protected abstract boolean apply(Player player);
}
