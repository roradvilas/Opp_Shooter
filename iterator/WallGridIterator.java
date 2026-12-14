package iterator;

import java.awt.Point;
import java.util.NoSuchElementException;

/**
 * Concrete iterator over a 2D array of tiles ({@code walls[y][x]}). It walks the grid row by row and returns
 * only the tiles that are walls, as tile coordinates ({@code Point.x} = column, {@code Point.y} = row).
 */
public final class WallGridIterator implements GameIterator<Point> {
    private final boolean[][] walls;
    private int row, column;

    public WallGridIterator(boolean[][] walls) {
        this.walls = walls;
    }

    @Override public boolean hasNext() {
        while (row < walls.length) {
            if (column >= walls[row].length) {
                row++;
                column = 0;
            } else if (walls[row][column]) {
                return true;
            } else {
                column++;
            }
        }
        return false;
    }

    @Override public Point next() {
        if (!hasNext()) throw new NoSuchElementException();
        return new Point(column++, row);
    }

    @Override public void reset() {
        row = 0;
        column = 0;
    }
}
