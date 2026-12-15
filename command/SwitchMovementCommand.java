package command;

import bridge.Player;
import memento.PlayerMemento;
import strategy.MovementType;

import java.util.Objects;

/** Memento caretaker: keeps the player's movement memento from before the switch and hands it back on undo. */
public final class SwitchMovementCommand implements Command {
    private final Player player;
    private final MovementType type;
    private PlayerMemento before;

    public SwitchMovementCommand(Player player, MovementType type) {
        this.player = Objects.requireNonNull(player);
        this.type = Objects.requireNonNull(type);
    }

    @Override public String execute() {
        MovementType oldType = player.getMovementType();
        before = player.saveMovement();
        player.setMovement(type);
        return "Player " + player.id + " movement " + oldType + " -> " + type;
    }

    @Override public String undo() {
        player.restore(before);
        return "Player " + player.id + " movement restored to " + player.getMovementType();
    }
}
