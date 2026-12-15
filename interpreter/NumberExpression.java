package interpreter;

/** Terminal expression: a number. */
public record NumberExpression(int value) implements Expression<Integer> {
    @Override public Integer interpret(Context context) { return value; }
}
