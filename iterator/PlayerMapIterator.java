package iterator;

import bridge.Player;

import java.util.Arrays;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Concrete iterator over a hash map of players keyed by id. It takes a sorted snapshot of the keys when it
 * is created (or reset), so players come out in ascending id order, and it looks each player up only when
 * it gets there: a player removed from the map during the walk (for example killed this tick) is skipped
 * instead of being returned or causing an error.
 */
public final class PlayerMapIterator implements GameIterator<Player> {
    private final Map<Integer, Player> players;
    private Integer[] ids;
    private int position;
    private Player upcoming;

    public PlayerMapIterator(Map<Integer, Player> players) {
        this.players = players;
        reset();
    }

    @Override public boolean hasNext() {
        while (upcoming == null && position < ids.length) upcoming = players.get(ids[position++]);
        return upcoming != null;
    }

    @Override public Player next() {
        if (!hasNext()) throw new NoSuchElementException();
        Player player = upcoming;
        upcoming = null;
        return player;
    }

    @Override public void reset() {
        ids = players.keySet().toArray(new Integer[0]);
        Arrays.sort(ids);
        position = 0;
        upcoming = null;
    }
}
