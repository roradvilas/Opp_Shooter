package interpreter;

import bridge.Player;
import facade.GameFacade;
import mediator.MatchMediator;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Interpreter context: what the expressions read and change while a console line runs. */
public final class Context {
    private final GameFacade game;
    private final MatchMediator mediator;
    private boolean stopRequested;

    public Context(GameFacade game, MatchMediator mediator) {
        this.game = Objects.requireNonNull(game);
        this.mediator = Objects.requireNonNull(mediator);
    }

    /** How a command reaches the clients and the bots. */
    MatchMediator mediator() { return mediator; }

    /** Every player in the match (bots included), ordered by id. */
    List<Player> players() {
        List<Player> players = game.players();
        players.sort(Comparator.comparingInt(p -> p.id));
        return players;
    }

    void requestStop() { stopRequested = true; }

    /** True once a {@code stop} command ran; the console then stops the server. */
    public boolean isStopRequested() { return stopRequested; }
}
