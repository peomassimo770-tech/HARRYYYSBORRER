package it.bacchetta.spell;

import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Piccolo gestore di effetti che durano nel tempo (aree, scudi, ferite che sanguinano...). */
public final class Zones {
    public interface Task {
        /** @return true per continuare, false per terminare */
        boolean tick(ServerWorld world, int age);
    }

    private static final class Entry {
        final ServerWorld world;
        final Task task;
        int age;

        Entry(ServerWorld world, Task task) {
            this.world = world;
            this.task = task;
        }
    }

    private static final List<Entry> LIST = new ArrayList<>();
    private static final List<Entry> PENDING = new ArrayList<>();

    private Zones() {}

    public static void add(ServerWorld world, Task task) {
        PENDING.add(new Entry(world, task));
    }

    public static void later(ServerWorld world, int delay, Runnable action) {
        add(world, (w, age) -> {
            if (age >= delay) {
                action.run();
                return false;
            }
            return true;
        });
    }

    public static void clear() {
        LIST.clear();
        PENDING.clear();
    }

    public static void tick() {
        if (!PENDING.isEmpty()) {
            LIST.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Entry> it = LIST.iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            boolean keep;
            try {
                keep = e.task.tick(e.world, e.age++);
            } catch (Throwable t) {
                keep = false;
            }
            if (!keep) it.remove();
        }
    }
}
