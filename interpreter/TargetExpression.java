package interpreter;

import bridge.Player;

import java.util.List;

/** Terminal expression: {@code all}, {@code humans}, {@code bots} or one player id. Bots have negative ids. */
public record TargetExpression(String target) implements Expression<List<Player>> {
    @Override public List<Player> interpret(Context context) {
        return context.players().stream().filter(this::matches).toList();
    }

    private boolean matches(Player p) {
        return switch (target) {
            case "all" -> true;
            case "humans" -> p.id > 0;
            case "bots" -> p.id < 0;
            default -> p.id == Integer.parseInt(target);
        };
    }
}
