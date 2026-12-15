package interpreter;

/** Terminal expression: {@code say <text>}. The text is the rest of the line. */
public record SayExpression(String text) implements Expression<String> {
    @Override public String interpret(Context context) {
        return "Sent to " + context.mediator().say(text) + " client(s)";
    }
}
