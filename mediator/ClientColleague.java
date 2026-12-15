package mediator;

/** Colleague: one connected player. */
public interface ClientColleague {
    int id();
    void receiveMessage(String text);
}
