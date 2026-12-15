package game;

import flyweight.Tile;
import flyweight.TileFactory;
import flyweight.TileKind;

import java.util.ArrayList;
import java.util.Random;

/** Builds a map in tile coordinates. Reusing a seed reproduces the same walls. */
public final class WorldGenerator {
    private static final int WIDTH = 60, HEIGHT = 40, OBSTACLES = 55;

    private long seed = System.currentTimeMillis();

    public WorldGenerator seed(long seed) { this.seed = seed; return this; }

    public World generate() {
        Random random = new Random(seed);
        Tile[][] tiles = new Tile[HEIGHT][WIDTH];
        Tile floor = TileFactory.get(TileKind.FLOOR), wall = TileFactory.get(TileKind.WALL);
        for (int y = 0; y < HEIGHT; y++)
            for (int x = 0; x < WIDTH; x++)
                tiles[y][x] = x == 0 || y == 0 || x == WIDTH - 1 || y == HEIGHT - 1 ? wall : floor;

        for (int i = 0; i < OBSTACLES; i++) {
            int x = 2 + random.nextInt(WIDTH - 5), y = 2 + random.nextInt(HEIGHT - 5);
            int w = 1 + random.nextInt(4), h = 1 + random.nextInt(3);
            for (int yy = y; yy < Math.min(HEIGHT - 1, y + h); yy++)
                for (int xx = x; xx < Math.min(WIDTH - 1, x + w); xx++) tiles[yy][xx] = wall;
        }
        return new World(WIDTH, HEIGHT, tiles, new ArrayList<>(), seed);
    }
}
