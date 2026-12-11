package avira.event.impl;

import avira.event.Event;
import net.minecraft.util.IChatComponent;

public class EventChat extends Event {

    private final IChatComponent message;

    public EventChat(IChatComponent message) {
        this.message = message;
    }

    public IChatComponent getMessage() {
        return message;
    }
}
