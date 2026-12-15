package interpreter;

/** Terminal expression: {@code bots stop} or {@code bots follow}. */
public record BotsExpression(boolean following) implements Expression<String> {
    @Override public String interpret(Context context) {
        if (!context.mediator().setBotsFollowing(following)) return "This server has no bots";
        return following ? "The bots follow the players" : "The bots stopped";
    }
}
