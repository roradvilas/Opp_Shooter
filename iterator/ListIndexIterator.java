package iterator;

import java.util.List;
import java.util.NoSuchElementException;


public final class ListIndexIterator<T> implements GameIterator<T> {
    private final List<T> list;
    private int index;

    public ListIndexIterator(List<T> list) {
        this.list = list;
    }

    @Override public boolean hasNext() { return index < list.size(); }

    @Override public T next() {
        if (!hasNext()) throw new NoSuchElementException();
        return list.get(index++);
    }

    @Override public void reset() { index = 0; }
}
