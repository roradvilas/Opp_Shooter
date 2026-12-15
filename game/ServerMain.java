package game;

import abstractfactory.CombatFactory;
import abstractfactory.TrainingFactory;
import bridge.PlayerType;
import composite.Bot;
import composite.BotSquad;
import facade.GameFacade;

/**
 * Usage: java game.ServerMain [--training] [port]
 * <p>
 * --training: players cannot die, get 999 ammo and logged shots, occasional moves are flagged as invalid and undone, and a squad of two bots chases the player closest to its leader.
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

        if (training) {
            GameFacade game = new GameFacade(new TrainingFactory(), TRAINING_INVALID_MOVE_CHANCE);
            new GameServer(port, game, new BotController(game, new BotSquad("Alpha")
                    .add(new Bot(-1, PlayerType.HEAVY))
                    .add(new Bot(-2, PlayerType.NORMAL)))).start();
        } else {
            new GameServer(port, new GameFacade(new CombatFactory())).start();
        }
    }
}
