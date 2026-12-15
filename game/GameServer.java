package game;

import abstractfactory.CombatFactory;
import bridge.Player;
import facade.GameFacade;
import facade.PlayerInput;
import facade.Protocol;
import interpreter.Context;
import interpreter.Expression;
import mediator.ClientColleague;
import mediator.MatchMediator;
import mediator.ServerMatchMediator;
import observer.PlayerEvent;
import observer.PlayerObserver;
import proxy.ClientGameProxy;
import proxy.GameService;
import singleton.Logger;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/** Sockets and threads; message formats live in {@link Protocol} and all game rules behind the {@link GameFacade}. */
public class GameServer {
    private final int port;
    private final GameFacade game;
    private final BotController bots;
    private final MatchMediator mediator;
    private final Map<Integer, Client> clients = new ConcurrentHashMap<>();
    private int nextPlayerId = 1;

    public GameServer(int port) {
        this(port, new GameFacade(new CombatFactory()));
    }

    public GameServer(int port, GameFacade game) {
        this(port, game, null, new ServerMatchMediator());
    }

    /** {@code bots} may be null for a server without bots. */
    public GameServer(int port, GameFacade game, BotController bots, MatchMediator mediator) {
        this.port = port;
        this.game = Objects.requireNonNull(game);
        this.bots = bots;
        this.mediator = Objects.requireNonNull(mediator);
    }

    public void start() throws IOException {
        Logger.getInstance().log("PvP server listening on ws://0.0.0.0:" + port);
        try (ServerSocket server = new ServerSocket(port)) {
            new Thread(this::gameLoop, "game-loop").start();
            while (true) {
                Socket socket = server.accept();
                try {
                    WebSocketServer ws = new WebSocketServer(socket);
                    if (!ws.handshake()) { socket.close(); continue; }

                    int id = nextPlayerId++;
                    Client client = new Client(id, ws);
                    synchronized (this) {
                        clients.put(id, client);
                        client.send(Protocol.welcome(id, game.worldSeed()));
                        mediator.clientConnected(client);
                    }
                    new Thread(client, "player-" + id).start();
                } catch (Exception e) {
                    try { socket.close(); } catch (IOException ignored) {}
                    e.printStackTrace();
                }
            }
        }
    }

    /** Runs a console command between two ticks: the lock keeps it apart from the game loop and client messages. */
    public synchronized String run(Expression<String> command, Context context) { return command.interpret(context); }

    /** Closes every client connection and ends the server process. */
    public synchronized void stop() {
        for (Client c : clients.values()) try { c.ws.close(); } catch (IOException ignored) {}
        System.exit(0);
    }

    private void gameLoop() {
        final long tick = 1000 / 60;
        long next = System.currentTimeMillis();

        while (true) {
            long now = System.currentTimeMillis();
            if (now >= next) {
                update(now);
                broadcastState();
                next += tick;
                if (now - next > 1000) next = now;
            } else {
                try { Thread.sleep(Math.min(2, next - now)); }
                catch (InterruptedException ignored) {}
            }
        }
    }

    private synchronized void update(long now) {
        if (bots != null) bots.update(now);
        for (Client c : clients.values()) c.game.applyInput(c.id, c.input, now);

        for (int id : game.tick(now)) {
            Client victim = clients.get(id);
            if (victim != null) {
                victim.input = PlayerInput.idle(victim.input.mouseX(), victim.input.mouseY());
                try {
                    victim.send(Protocol.DIED);
                    mediator.playerDied(victim);
                }
                catch (IOException e) { disconnect(id); }
            }
        }
    }

    private synchronized void broadcastState() {
        String state = game.stateMessage();
        for (Client c : clients.values()) {
            try { c.send(state); }
            catch (Exception e) { disconnect(c.id); }
        }
    }

    private synchronized void disconnect(int id) {
        Client c = clients.remove(id);
        game.remove(id);
        if (c == null) return;
        try { c.ws.close(); } catch (Exception ignored) {}
        mediator.clientLeft(c);
    }

    private synchronized void handleMessage(Client client, String msg) throws IOException {
        if (!clients.containsKey(client.id)) return;
        Protocol.SpawnRequest request = Protocol.parseSpawn(msg);
        if (request != null) {
            Player player = client.game.spawn(client.id, request.type(), request.weapon(), request.armor());
            if (player == null) return;
            player.addObserver(client);
            client.input = PlayerInput.idle(player.x + 100, player.y);
            client.send(Protocol.SPAWNED);
            mediator.playerSpawned(client);
        } else {
            PlayerInput input = Protocol.parseInput(msg);
            if (input != null) client.input = input;
        }
    }

    private class Client implements Runnable, PlayerObserver, ClientColleague {
        final int id;
        final WebSocketServer ws;
        /** Protection proxy: this connection can only act on its own player. */
        final GameService game;
        volatile PlayerInput input = PlayerInput.idle(0, 0);

        Client(int id, WebSocketServer ws) {
            this.id = id; this.ws = ws;
            this.game = new ClientGameProxy(id, GameServer.this.game);
        }

        void send(String text) throws IOException { ws.sendText(text); }

        @Override public int id() { return id; }

        /** Mediator: a text the mediator chose to send to this player. */
        @Override public void receiveMessage(String text) {
            try { send(Protocol.message(text)); }
            catch (IOException e) { disconnect(id); }
        }

        /** Observer: an event of this client's own player. */
        @Override public void onPlayerEvent(PlayerEvent event) {
            try { send(Protocol.event(event)); }
            catch (IOException e) { disconnect(id); }
        }

        @Override public void run() {
            try {
                while (true) {
                    String msg = ws.readText();
                    if (msg == null) break;
                    handleMessage(this, msg);
                }
            } catch (Exception ignored) {
            } finally {
                disconnect(id);
            }
        }
    }
}
