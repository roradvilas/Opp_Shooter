package composite;

import bridge.Player;
import game.BotController;

import java.util.ArrayList;
import java.util.List;

/**
 * Composite: a named group of bots or of other squads. The whole squad chases one target: the one it was given,
 * or else the player closest to its leader (its first bot).
 */
public final class BotSquad implements BotUnit {
    private final String name;
    private final List<BotUnit> members = new ArrayList<>();

    public BotSquad(String name) { this.name = name; }

    public String name() { return name; }

    public BotSquad add(BotUnit member) {
        members.add(member);
        return this;
    }

    public void remove(BotUnit member) { members.remove(member); }

    @Override public List<Integer> ids() {
        List<Integer> ids = new ArrayList<>();
        for (BotUnit member : members) ids.addAll(member.ids());
        return ids;
    }

    @Override public void update(BotController bots, long now, Player target) {
        if (target == null) {
            List<Integer> ids = ids();
            if (!ids.isEmpty()) target = bots.closestHuman(ids.get(0));
        }
        for (BotUnit member : members) member.update(bots, now, target);
    }
}
