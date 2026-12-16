package flyweight;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

/** Flyweight factory: creates each kind of tile once and then always returns that same object. */
public final class TileFactory {
    private static final Map<TileKind, Tile> TILES = new EnumMap<>(TileKind.class);

    private TileFactory() {}

    /** The shared tile. Synchronized because maps are generated on more than one thread. */
    public static synchronized Tile get(TileKind kind) {
        return TILES.computeIfAbsent(kind, TileFactory::create);
    }

    /** Always a new tile. Only {@link FlyweightDemo} calls this directly, to measure the map without sharing. */
    static Tile create(TileKind kind) {
        Color border = new Color(52, 52, 55);
        return switch (kind) {
            case FLOOR -> new ConcreteTile(false, new Color(45, 45, 48), border);
            case WALL -> new ConcreteTile(true, new Color(70, 70, 75), border);
        };
    }
}
