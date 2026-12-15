package interpreter;

import bridge.Player;

import java.util.List;

/** Terminal expression: {@code list}. Shows the player ids that other commands can use as a target. */
public record ListExpression() implements Expression<String> {
    @Override public String interpret(Context context) {
        List<Player> players = context.players();
        if (players.isEmpty()) return "No players in the match";
        StringBuilder text = new StringBuilder("Players in the match:");
        for (Player p : players)
            text.append(String.format("%n  id %-4d %-6s %-7s HP %d/%d, ammo %d",
                    p.id, p.id < 0 ? "bot" : "human", p.type.name(), p.health, p.maxHealth, p.ammo));
        return text.toString();
    }
}
