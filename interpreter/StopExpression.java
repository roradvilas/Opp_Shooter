package interpreter;

/** Terminal expression: {@code stop}. The console stops the server after it has printed the answer. */
public record StopExpression() implements Expression<String> {
    @Override public String interpret(Context context) {
        context.requestStop();
        return "Stopping the server";
    }
}
