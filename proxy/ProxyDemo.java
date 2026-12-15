package proxy;

import abstractfactory.CombatFactory;
import bridge.ArmorType;
import bridge.PlayerType;
import facade.GameFacade;
import facade.PlayerInput;
import strategy.WeaponType;

import java.util.ArrayList;
import java.util.List;

/**
 * Measures the proxies' speed and memory use against the real game.
 * Usage: java -cp out proxy.ProxyDemo
 */
public final class ProxyDemo {
    private static final int GAMES = 200;
    private static final int PROXIES = 100_000;
    private static final int CALLS = 1_000_000;
    /** Static so the measured objects stay reachable while their memory is read. */
    private static final List<Object> keep = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("=== Virtual proxy: " + GAMES + " games created ===");
        long memory = usedMemory(), start = System.nanoTime();
        for (int i = 0; i < GAMES; i++) keep.add(new GameFacade(new CombatFactory()));
        report("real GameFacade", start, memory, GAMES);

        keep.clear();
        memory = usedMemory();
        start = System.nanoTime();
        for (int i = 0; i < GAMES; i++) keep.add(new LazyGameProxy(() -> new GameFacade(new CombatFactory())));
        report("LazyGameProxy (not used yet)", start, memory, GAMES);

        LazyGameProxy lazy = (LazyGameProxy) keep.get(0);
        start = System.nanoTime();
        lazy.worldSeed();
        System.out.printf("first call on one proxy creates the game: %.2f ms, created=%b%n",
                (System.nanoTime() - start) / 1e6, lazy.isCreated());

        System.out.println("\n=== Protection proxy: " + CALLS + " applyInput calls ===");
        GameFacade game = new GameFacade(new CombatFactory());
        game.spawn(1, PlayerType.NORMAL, WeaponType.PISTOL, ArmorType.NONE);
        GameService guarded = new ClientGameProxy(1, game);
        PlayerInput idle = PlayerInput.idle(0, 0);
        for (int i = 0; i < CALLS; i++) { game.applyInput(1, idle, i); guarded.applyInput(1, idle, i); } // warm-up
        start = System.nanoTime();
        for (int i = 0; i < CALLS; i++) game.applyInput(1, idle, i);
        long direct = System.nanoTime() - start;
        start = System.nanoTime();
        for (int i = 0; i < CALLS; i++) guarded.applyInput(1, idle, i);
        long proxied = System.nanoTime() - start;
        System.out.printf("direct GameFacade: %.1f ns/call%n", (double) direct / CALLS);
        System.out.printf("ClientGameProxy:   %.1f ns/call (%+.1f%%)%n",
                (double) proxied / CALLS, 100.0 * (proxied - direct) / direct);

        keep.clear();
        memory = usedMemory();
        start = System.nanoTime();
        for (int i = 0; i < PROXIES; i++) keep.add(new ClientGameProxy(i, game));
        report("ClientGameProxy", start, memory, PROXIES);
    }

    private static void report(String what, long start, long memoryBefore, int count) {
        double ms = (System.nanoTime() - start) / 1e6;
        long bytes = usedMemory() - memoryBefore;
        System.out.printf("%-30s %8.2f ms  %,12d bytes  (%,d bytes each)%n", what, ms, bytes, bytes / count);
    }

    /** Approximate heap in use after a garbage collection request. */
    private static long usedMemory() {
        Runtime runtime = Runtime.getRuntime();
        for (int i = 0; i < 3; i++) System.gc();
        return runtime.totalMemory() - runtime.freeMemory();
    }
}
