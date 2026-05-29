package com.wy.agent.core.session;

public class Message {
    public enum Role { USER, ASSISTANT, SYSTEM, TOOL }

    private final Role role;
    private final String content;
    private final long timestamp;

    public Message(Role role, String content) {
        this.role = role;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
    }

    public static Message userMessage(String content) { return new Message(Role.USER, content); }
    public static Message assistantMessage(String content) { return new Message(Role.ASSISTANT, content); }
    public static Message systemMessage(String content) { return new Message(Role.SYSTEM, content); }
    public static Message toolMessage(String content) { return new Message(Role.TOOL, content); }

    public Role getRole() { return role; }
    public String getContent() { return content; }
    public long getTimestamp() { return timestamp; }
}
