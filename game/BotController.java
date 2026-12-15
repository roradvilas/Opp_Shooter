package game;

import bridge.ArmorType;
import bridge.Player;
import bridge.PlayerType;
import composite.BotUnit;
import facade.GameFacade;
import facade.PlayerInput;
import iterator.GameIterator;
import strategy.MovementType;
import strategy.WeaponType;
import visitor.NearestTargetVisitor;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Server-side bots. They play through the same {@link GameFacade} calls a network client uses
 * (spawn, applyInput) and walk toward a human player, routing around walls. Composite client: it drives one
 * {@link BotUnit}, a single bot or a squad, without knowing which.
 */
public final class BotController {
    /** Bots stop this close to their target instead of jittering on top of it. */
    private static final double STOP_DISTANCE = 60;
    /**
     * Ignore offsets this small on an axis so the bot does not zigzag. It must stay under the 4 px of
     * slack a player has in a one-tile corridor, or a bot a few pixels off-centre jams on a corner.
     */
    private static final double DEAD_ZONE = 2;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final GameFacade game;
    private final BotUnit root;
    private final List<Integer> botIds;
    /** Players and routes for the current tick, so bots chasing the same tile share one search. */
    private List<Player> players = List.of();
    private final Map<Integer, int[][]> routes = new HashMap<>();
    /** The map is rebuilt from the shared seed, exactly like a client does, to find routes. */
    private final boolean[][] open;
    private final int cols, rows;

    public BotController(GameFacade game, BotUnit root) {
        this.game = game;
        this.root = root;
        this.botIds = root.ids();

        World world = new WorldGenerator().seed(game.worldSeed()).generate();
        cols = world.getWidth() / World.TILE;
        rows = world.getHeight() / World.TILE;
        open = new boolean[rows][cols];
        for (boolean[] row : open) Arrays.fill(row, true);
        GameIterator<Point> walls = world.wallTiles();
        while (walls.hasNext()) {
            Point wall = walls.next();
            open[wall.y][wall.x] = false;
        }
    }

    /** One tick for every bot: the bot tree decides who chases whom, {@link #drive} moves each bot. */
    public void update(long now) {
        players = game.players();
        routes.clear();
        root.update(this, now, null);
    }

    /** Respawns the bot if it is missing, then gives it one tick of input chasing the target (or its closest human). */
    public void drive(int id, PlayerType type, Player target, long now) {
        Player bot = game.hasPlayer(id) ? find(id) : game.spawn(id, type, WeaponType.ASSAULT_RIFLE, ArmorType.PLATED);
        if (target == null) target = closestHuman(bot);
        if (bot == null || target == null) return;
        Player chased = target;
        int[][] route = routes.computeIfAbsent(tileY(chased) * cols + tileX(chased),
                k -> distancesFrom(tileX(chased), tileY(chased)));
        game.applyInput(id, chase(bot, chased, route), now);
    }

    /** The human closest to the given bot, or null if that bot is not in the match. */
    public Player closestHuman(int botId) { return closestHuman(find(botId)); }

    private Player find(int id) {
        for (Player p : players) if (p.id == id) return p;
        return null;
    }

    /** Visits every game object with a {@link NearestTargetVisitor} that ignores the bots themselves. */
    private Player closestHuman(Player bot) {
        if (bot == null) return null;
        NearestTargetVisitor nearest = new NearestTargetVisitor(bot, botIds::contains);
        game.visit(nearest);
        return nearest.nearest();
    }

    private PlayerInput chase(Player bot, Player target, int[][] route) {
        boolean moving = Math.hypot(target.x - bot.x, target.y - bot.y) > STOP_DISTANCE;
        double goalX = target.x, goalY = target.y;

        // Head for the centre of the neighbouring tile that is one step closer to the target.
        int bx = tileX(bot), by = tileY(bot);
        int steps = route[by][bx];
        if (steps > 0) {
            for (int[] d : STEPS) {
                int nx = bx + d[0], ny = by + d[1];
                if (nx >= 0 && ny >= 0 && nx < cols && ny < rows && route[ny][nx] == steps - 1) {
                    goalX = nx * World.TILE + World.TILE / 2.0;
                    goalY = ny * World.TILE + World.TILE / 2.0;
                    break;
                }
            }
        }

        double dx = goalX - bot.x, dy = goalY - bot.y;
        return new PlayerInput(moving && dy < -DEAD_ZONE, moving && dy > DEAD_ZONE,
                moving && dx < -DEAD_ZONE, moving && dx > DEAD_ZONE,
                false, target.x, target.y, MovementType.WALK);
    }

    /** Breadth-first walking distance, in tiles, from every reachable tile to the given tile; -1 if unreachable. */
    private int[][] distancesFrom(int tx, int ty) {
        int[][] dist = new int[rows][cols];
        for (int[] row : dist) Arrays.fill(row, -1);
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        dist[ty][tx] = 0;
        queue.add(new int[]{tx, ty});
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            for (int[] d : STEPS) {
                int nx = c[0] + d[0], ny = c[1] + d[1];
                if (nx < 0 || ny < 0 || nx >= cols || ny >= rows || !open[ny][nx] || dist[ny][nx] >= 0) continue;
                dist[ny][nx] = dist[c[1]][c[0]] + 1;
                queue.add(new int[]{nx, ny});
            }
        }
        return dist;
    }

    private int tileX(Player p) { return Math.max(0, Math.min(cols - 1, (int)p.x / World.TILE)); }
    private int tileY(Player p) { return Math.max(0, Math.min(rows - 1, (int)p.y / World.TILE)); }
}
