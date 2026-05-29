package com.wy.agent.core.session;

import java.util.ArrayList;
import java.util.List;

public class Session {
    private final String id;
    private final List<Message> messages;

    public Session(String id) {
        this.id = id;
        this.messages = new ArrayList<>();
    }

    public Session(String id, List<Message> messages) {
        this.id = id;
        this.messages = new ArrayList<>(messages);
    }

    public String getId() { return id; }
    public List<Message> getMessages() { return List.copyOf(messages); }
    public void addMessage(Message message) { messages.add(message); }
}
