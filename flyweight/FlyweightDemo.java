package flyweight;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.function.Function;

/**
 * Simple memory and speed measurements: a new object for every tile versus shared flyweights.
 * Usage: {@code java flyweight.FlyweightDemo}
 */
public final class FlyweightDemo {
    private static final int TILES = 1_000_000;
    private static final int ROUNDS = 10;
    private static final int FRAMES = 2_000;
    private static final int COLUMNS = 27, ROWS = 19, SIZE = 40; // the most tiles the game draws in one frame

    public static void main(String[] args) {
        Function<TileKind, Tile> separate = TileFactory::create;
        Function<TileKind, Tile> shared = TileFactory::get;

        // Warm-up: lets the JVM compile the code first, so the first measurement is not slower than the second.
        createTime(separate);
        createTime(shared);
        drawTime(separate);
        drawTime(shared);

        System.out.printf("%-34s %12s %12s%n", "", "separate", "flyweight");
        System.out.printf("%-34s %9.2f MB %9.2f MB%n", "Memory, 1,000,000 tiles", memory(separate), memory(shared));
        System.out.printf("%-34s %9.2f ms %9.2f ms%n", "Create 1,000,000 tiles (average)",
                createTime(separate), createTime(shared));
        System.out.printf("%-34s %9.3f ms %9.3f ms%n", "Draw one frame, 513 tiles (average)",
                drawTime(separate), drawTime(shared));
    }

    private static Tile[] createMap(Function<TileKind, Tile> source) {
        Tile[] map = new Tile[TILES];
        for (int i = 0; i < TILES; i++) map[i] = source.apply(kind(i));
        return map;
    }

    /** Heap used by one map: used memory after creating it minus used memory before. */
    private static double memory(Function<TileKind, Tile> source) {
        long before = usedMemory();
        Tile[] map = createMap(source);
        long after = usedMemory();
        if (map[0].isSolid() == map[1].isSolid()) throw new AssertionError(); // also keeps the map in memory
        return (after - before) / 1_000_000.0;
    }

    private static long usedMemory() {
        System.gc();
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private static double createTime(Function<TileKind, Tile> source) {
        long total = 0;
        for (int i = 0; i < ROUNDS; i++) {
            System.gc(); // removes the previous map outside the measured time
            long start = System.nanoTime();
            createMap(source);
            total += System.nanoTime() - start;
        }
        return total / 1_000_000.0 / ROUNDS;
    }

    /** "Separate" makes new colors for every drawn tile, like the game did before the flyweight. */
    private static double drawTime(Function<TileKind, Tile> source) {
        BufferedImage image = new BufferedImage(COLUMNS * SIZE, ROWS * SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        long start = System.nanoTime();
        for (int frame = 0; frame < FRAMES; frame++)
            for (int i = 0; i < COLUMNS * ROWS; i++)
                source.apply(kind(i)).draw(g, i % COLUMNS * SIZE, i / COLUMNS * SIZE, SIZE);
        double average = (System.nanoTime() - start) / 1_000_000.0 / FRAMES;
        g.dispose();
        return average;
    }

    private static TileKind kind(int i) { return i % 2 == 0 ? TileKind.FLOOR : TileKind.WALL; }
}
