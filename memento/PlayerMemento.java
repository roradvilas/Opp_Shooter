package memento;

/**
 * Memento, narrow interface: what a caretaker sees of a saved {@code bridge.Player} state. It has no methods, so
 * a caretaker can only keep the memento and hand it back to {@code Player.restore}; it cannot read or change the
 * saved values. The wide interface ({@code Player.WideMemento}) and the memento records are private and nested
 * inside {@code Player}, and {@code Player.restore} accepts a memento only from the player that created it.
 */
public interface PlayerMemento {}
