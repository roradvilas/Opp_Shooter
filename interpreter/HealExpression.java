package interpreter;

import bridge.Player;

import java.util.List;

/** Nonterminal expression: {@code heal <target> <number>}. Health never goes above the player's maximum. */
public record HealExpression(Expression<List<Player>> target, Expression<Integer> amount) implements Expression<String> {
    @Override public String interpret(Context context) {
        int health = amount.interpret(context);
        List<Player> players = target.interpret(context);
        for (Player p : players) p.health = Math.min(p.maxHealth, p.health + health);
        return "Healed " + players.size() + " player(s) by up to " + health + " HP";
    }
}
