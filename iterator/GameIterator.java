package iterator;

import java.util.function.Consumer;

/**
 * Iterator: walks the elements of a collection without exposing how the collection stores them.
 * The game keeps its objects in three different structures, each with its own concrete iterator:
 * <ul>
 *   <li>{@link PlayerMapIterator} - players in a {@code Map<Integer, Player>} (hash map),</li>
 *   <li>{@link ListIndexIterator} - bullets and loot in a {@code List} (array list),</li>
 *   <li>{@link WallGridIterator} - wall tiles in a {@code boolean[][]} (2D array).</li>
 * </ul>
 * Client code only ever uses these operations, whatever the structure behind them.
 */
public interface GameIterator<T> {
    boolean hasNext();

    /** @throws java.util.NoSuchElementException if there is no next element */
    T next();

    /** Starts the walk again from the first element. */
    void reset();

    default void forEachRemaining(Consumer<? super T> action) {
        while (hasNext()) action.accept(next());
    }
}
