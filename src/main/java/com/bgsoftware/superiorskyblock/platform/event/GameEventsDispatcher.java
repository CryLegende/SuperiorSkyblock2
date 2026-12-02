package com.bgsoftware.superiorskyblock.platform.event;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.core.events.EventsDispatcher;
import com.bgsoftware.superiorskyblock.listener.AbstractGameEventListener;

public class GameEventsDispatcher extends EventsDispatcher<
        AbstractGameEventListener,
        GameEventType<?>,
        GameEventPriority,
        GameEvent<?>> {

    // Captures are per thread (see EventsDispatcher), and so are their flags: the scheduled ticks
    // tracker captures on several region threads at once.
    private final ThreadLocal<int[]> capturedEventsFlags = ThreadLocal.withInitial(() -> new int[1]);

    public GameEventsDispatcher(SuperiorSkyblockPlugin plugin) {
        super(plugin, GameEventPriority.class, GameEventType.values());
    }

    @Override
    public void startCaptureEvents() {
        this.startCaptureEvents(0xFFFFFFFF);
    }

    public void startCaptureEvents(@GameEventFlags int capturedEventsFlags) {
        super.startCaptureEvents();
        this.capturedEventsFlags.get()[0] = capturedEventsFlags;
    }

    @Override
    protected boolean filterCapturedEvent(GameEvent<?> event) {
        int capturedEventsFlags = this.capturedEventsFlags.get()[0];
        return capturedEventsFlags == 0xFFFFFFFF || (event.getType().getFlags() & capturedEventsFlags) != 0;
    }

}
