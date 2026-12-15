package mediator;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Concrete mediator: holds every rule about who hears what. The bots and the console are optional (combat mode
 * has no bots). All calls come from code that holds the lock of {@code game.GameServer}. The map is concurrent
 * because a failed send removes that client while the mediator goes through the map.
 */
public final class ServerMatchMediator implements MatchMediator {
    private final Map<Integer, ClientColleague> clients = new ConcurrentHashMap<>();
    private BotColleague bots;
    private ConsoleColleague console;

    public void setBots(BotColleague bots) { this.bots = bots; }
    public void setConsole(ConsoleColleague console) { this.console = console; }

    @Override public void clientConnected(ClientColleague client) {
        clients.put(client.id(), client);
        tellConsole("Player " + client.id() + " connected");
    }

    @Override public void clientLeft(ClientColleague client) {
        clients.remove(client.id());
        tellConsoleAndOthers(client, "Player " + client.id() + " left");
    }

    @Override public void playerSpawned(ClientColleague client) {
        tellConsoleAndOthers(client, "Player " + client.id() + " joined the match");
    }

    @Override public void playerDied(ClientColleague client) {
        tellConsoleAndOthers(client, "Player " + client.id() + " died");
    }

    /** Only the player that was caught hears about it. */
    @Override public void botReached(int botId, int playerId) {
        ClientColleague client = clients.get(playerId);
        if (client != null) client.receiveMessage("Bot " + botId + " found you");
    }

    @Override public int say(String text) {
        int receivers = clients.size();
        tellClients("Server: " + text);
        return receivers;
    }

    @Override public boolean setBotsFollowing(boolean following) {
        if (bots == null) return false;
        bots.setFollowing(following);
        tellClients(following ? "The bots follow you again" : "The bots stopped");
        return true;
    }

    private void tellConsoleAndOthers(ClientColleague sender, String text) {
        tellConsole(text);
        for (ClientColleague client : clients.values())
            if (client != sender) client.receiveMessage(text);
    }

    private void tellClients(String text) {
        for (ClientColleague client : clients.values()) client.receiveMessage(text);
    }

    private void tellConsole(String text) {
        if (console != null) console.show(text);
    }
}
