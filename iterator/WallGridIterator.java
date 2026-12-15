package iterator;

import flyweight.Tile;

import java.awt.Point;
import java.util.NoSuchElementException;

/**
 * Concrete iterator over a 2D array of tiles ({@code tiles[y][x]}). It walks the grid row by row and returns
 * only the tiles that are walls, as tile coordinates ({@code Point.x} = column, {@code Point.y} = row).
 */
public final class WallGridIterator implements GameIterator<Point> {
    private final Tile[][] tiles;
    private int row, column;

    public WallGridIterator(Tile[][] tiles) {
        this.tiles = tiles;
    }

    @Override public boolean hasNext() {
        while (row < tiles.length) {
            if (column >= tiles[row].length) {
                row++;
                column = 0;
            } else if (tiles[row][column].isSolid()) {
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
