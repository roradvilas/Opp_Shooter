package flyweight;

import java.awt.Graphics2D;

/**
 * Flyweight interface: one kind of map tile. The position and size are extrinsic state: they differ for every
 * tile on the map, so the caller passes them in and the tile never stores them.
 */
public interface Tile {
    boolean isSolid();
    void draw(Graphics2D g, int x, int y, int size);
}
