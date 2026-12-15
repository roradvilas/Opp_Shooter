package interpreter;

import bridge.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Turns one console line into a tree of {@link Expression}s. There is one method per grammar rule:
 *
 * <pre>
 * command := "give" target "ammo" number | "heal" target number | "list" | "stop"
 *          | "bots" ( "stop" | "follow" ) | "say" text
 * target  := "all" | "humans" | "bots" | player id
 * number  := 1 .. 9999
 * text    := the rest of the line
 * </pre>
 *
 * The whole line is parsed before anything runs, so a line with a mistake changes nothing.
 */
public final class CommandParser {
    public static final String USAGE =
            "Commands: list | give <target> ammo <number> | heal <target> <number> | bots stop | bots follow | say <text> | stop. "
            + "Targets: all, humans, bots or a player id.";
    private static final int MAX_NUMBER = 9999;

    private final String[] words;
    private int position;

    private CommandParser(String line) { words = line.trim().split("\\s+"); }

    /** @throws IllegalArgumentException with a message for the user if the line does not follow the grammar */
    public static Expression<String> parse(String line) { return new CommandParser(line).line(); }

    /** A line is exactly one command, so no words may be left after it. */
    private Expression<String> line() {
        Expression<String> command = command();
        if (position < words.length)
            throw new IllegalArgumentException("Unexpected '" + words[position] + "' after the command");
        return command;
    }

    private Expression<String> command() {
        String word = next("a command");
        return switch (word) {
            case "give" -> {
                Expression<List<Player>> target = target();
                expect("ammo");
                yield new GiveExpression(target, number());
            }
            case "heal" -> new HealExpression(target(), number());
            case "list" -> new ListExpression();
            case "stop" -> new StopExpression();
            case "bots" -> new BotsExpression(following());
            case "say" -> new SayExpression(text());
            default -> throw new IllegalArgumentException("Unknown command '" + word + "'. " + USAGE);
        };
    }

    private boolean following() {
        String word = next("'stop' or 'follow'");
        return switch (word) {
            case "stop" -> false;
            case "follow" -> true;
            default -> throw new IllegalArgumentException("Expected 'stop' or 'follow' but found '" + word + "'");
        };
    }

    /** The rest of the line, with the letter case that the user typed. */
    private String text() {
        if (position >= words.length) throw new IllegalArgumentException("Expected a message at the end of the line");
        String text = String.join(" ", Arrays.copyOfRange(words, position, words.length));
        position = words.length;
        return text;
    }

    private Expression<List<Player>> target() {
        String word = next("a target");
        if (!List.of("all", "humans", "bots").contains(word)) integer(word, "a target (all, humans, bots or a player id)");
        return new TargetExpression(word);
    }

    private Expression<Integer> number() {
        String word = next("a number");
        int value = integer(word, "a number");
        if (value < 1 || value > MAX_NUMBER)
            throw new IllegalArgumentException("The number must be from 1 to " + MAX_NUMBER + ", not " + word);
        return new NumberExpression(value);
    }

    private static int integer(String word, String expected) {
        try { return Integer.parseInt(word); }
        catch (NumberFormatException e) {
            throw new IllegalArgumentException("Expected " + expected + " but found '" + word + "'");
        }
    }

    private void expect(String word) {
        String found = next("'" + word + "'");
        if (!found.equals(word)) throw new IllegalArgumentException("Expected '" + word + "' but found '" + found + "'");
    }

    /** The next word in lower case: the keywords ignore the letter case. */
    private String next(String expected) {
        if (position >= words.length) throw new IllegalArgumentException("Expected " + expected + " at the end of the line");
        return words[position++].toLowerCase(Locale.ROOT);
    }
}
