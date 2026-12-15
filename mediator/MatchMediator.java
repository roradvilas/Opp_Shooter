package mediator;

/**
 * Mediator: the only object that the network clients, the bots and the server console use to reach each other.
 * A colleague reports what happened or what it wants; the mediator decides who must react and how.
 */
public interface MatchMediator {
    void clientConnected(ClientColleague client);
    void clientLeft(ClientColleague client);
    void playerSpawned(ClientColleague client);
    void playerDied(ClientColleague client);

    /** A bot has caught up with a player. */
    void botReached(int botId, int playerId);

    /** The console speaks to the players. Returns how many clients the message was sent to. */
    int say(String text);

    /** The console starts or stops the bots. Returns false if this server has no bots. */
    boolean setBotsFollowing(boolean following);
}
