package interpreter;

/**
 * Interpreter: one rule of the console language. Terminal expressions ({@link NumberExpression},
 * {@link TargetExpression}, {@link ListExpression}, {@link StopExpression}, {@link SayExpression}, {@link BotsExpression}) contain no other expressions;
 * nonterminal expressions ({@link GiveExpression}, {@link HealExpression}) do.
 *
 * @param <T> what the rule means: a number, a list of players, or (for a command) the text to print
 */
public interface Expression<T> {
    T interpret(Context context);
}
