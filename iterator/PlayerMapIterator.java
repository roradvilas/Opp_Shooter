package iterator;

import bridge.Player;

import java.util.Arrays;
import java.util.Map;
import java.util.NoSuchElementException;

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
