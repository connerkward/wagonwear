package io.github.connerkward.wagonwear.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side set of entity ids whose wagon is currently broken down (fed by WagonWearNet). */
public final class ClientBroken {
    private static final Set<Integer> BROKEN = ConcurrentHashMap.newKeySet();

    private ClientBroken() {}

    public static void set(int entityId, boolean broken) {
        if (broken) BROKEN.add(entityId); else BROKEN.remove(entityId);
    }

    public static boolean is(int entityId) { return BROKEN.contains(entityId); }

    public static Set<Integer> all() { return BROKEN; }

    public static void clear() { BROKEN.clear(); }
}
