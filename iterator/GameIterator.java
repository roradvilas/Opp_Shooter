package iterator;

import java.util.function.Consumer;

public interface GameIterator<T> {
    boolean hasNext();

    T next();

    void reset();

    default void forEachRemaining(Consumer<? super T> action) {
        while (hasNext()) action.accept(next());
    }
}
