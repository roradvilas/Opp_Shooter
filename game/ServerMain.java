package game;

import abstractfactory.CombatFactory;
import abstractfactory.TrainingFactory;
import bridge.PlayerType;
import composite.Bot;
import composite.BotSquad;
import facade.GameFacade;
import mediator.ServerMatchMediator;

/**
 * Usage: java game.ServerMain [--training] [port]
 * <p>
 * --training: players cannot die, get 999 ammo and logged shots, occasional moves are flagged as invalid and undone, and a squad of two bots chases the player closest to its leader.
 * In both modes, commands typed in the terminal are run by the {@link ServerConsole}.
 */
public class ServerMain {
    /** Chance per move that training mode flags it as an invalid packet and undoes it. */
    private static final double TRAINING_INVALID_MOVE_CHANCE = 0.005;

    public static void main(String[] args) throws Exception {
        int port = 8080;
        boolean training = false;
        for (String arg : args) {
            if (arg.equals("--training")) training = true;
            else port = Integer.parseInt(arg);
        }

        ServerMatchMediator mediator = new ServerMatchMediator();
        GameFacade game;
        BotController bots = null;
        if (training) {
            game = new GameFacade(new TrainingFactory(), TRAINING_INVALID_MOVE_CHANCE);
            bots = new BotController(game, new BotSquad("Alpha")
                    .add(new Bot(-1, PlayerType.HEAVY))
                    .add(new Bot(-2, PlayerType.NORMAL)), mediator);
        } else {
            game = new GameFacade(new CombatFactory());
        }
        GameServer server = new GameServer(port, game, bots, mediator);
        ServerConsole console = new ServerConsole(server, game, mediator);
        mediator.setBots(bots);
        mediator.setConsole(console);
        console.start();
        server.start();
    }
}
