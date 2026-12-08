package net.mebahel.zombiehorde.platform;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Equivalent minimal de {@code net.fabricmc.fabric.api.event.Event} : une liste d'ecouteurs, appeles dans l'ordre d'inscription.
 * Le code du mod garde ainsi la forme Fabric ({@code ServerTickEvents.END_SERVER_TICK.register(...)}) ; {@link ForgeEventBridge} declenche
 * ces evenements depuis ceux du chargeur.
 */
public final class Event<T> {
    private final List<T> listeners = new CopyOnWriteArrayList<>();

    public void register(T listener) {
        listeners.add(listener);
    }

    void fire(Consumer<T> call) {
        for (T listener : listeners) call.accept(listener);
    }
}
