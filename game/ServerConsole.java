package game;

import facade.GameFacade;
import interpreter.CommandParser;
import interpreter.Context;
import interpreter.Expression;
import mediator.ConsoleColleague;
import mediator.MatchMediator;
import singleton.Logger;

import java.util.Scanner;

/** Interpreter client: reads command lines from the terminal of the server and runs them on its own thread. Also a mediator colleague. */
public final class ServerConsole implements Runnable, ConsoleColleague {
    private final GameServer server;
    private final Context context;

    public ServerConsole(GameServer server, GameFacade game, MatchMediator mediator) {
        this.server = server;
        this.context = new Context(game, mediator);
    }

    public void start() {
        Thread thread = new Thread(this, "console");
        thread.setDaemon(true);
        thread.start();
    }

    @Override public void show(String text) { Logger.getInstance().log("[match] " + text); }

    @Override public void run() {
        Logger.getInstance().log(CommandParser.USAGE);
        Scanner input = new Scanner(System.in);
        while (input.hasNextLine()) {
            String line = input.nextLine();
            if (line.isBlank()) continue;
            try {
                Expression<String> command = CommandParser.parse(line);
                Logger.getInstance().log(server.run(command, context));
            } catch (IllegalArgumentException e) {
                Logger.getInstance().log(e.getMessage());
            }
            if (context.isStopRequested()) server.stop();
        }
    }
}
