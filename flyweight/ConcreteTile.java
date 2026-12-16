package flyweight;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Concrete flyweight: holds only intrinsic state (the same for every tile of one kind). It is immutable, so
 * the whole map, and several threads, can safely share one object.
 */
final class ConcreteTile implements Tile {
    private final boolean solid;
    private final Color fill;
    private final Color border;

    ConcreteTile(boolean solid, Color fill, Color border) {
        this.solid = solid;
        this.fill = fill;
        this.border = border;
    }

    @Override public boolean isSolid() { return solid; }

    @Override public void draw(Graphics2D g, int x, int y, int size) {
        g.setColor(fill);
        g.fillRect(x, y, size, size);
        g.setColor(border);
        g.drawRect(x, y, size, size);
    }
}
