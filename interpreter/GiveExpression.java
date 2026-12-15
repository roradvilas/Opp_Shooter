package interpreter;

import bridge.Player;

import java.util.List;

/** Nonterminal expression: {@code give <target> ammo <number>}. */
public record GiveExpression(Expression<List<Player>> target, Expression<Integer> amount) implements Expression<String> {
    @Override public String interpret(Context context) {
        int ammo = amount.interpret(context);
        List<Player> players = target.interpret(context);
        for (Player p : players) p.ammo += ammo;
        return "Gave " + ammo + " ammo to " + players.size() + " player(s)";
    }
}
