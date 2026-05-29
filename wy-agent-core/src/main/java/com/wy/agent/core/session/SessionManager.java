package com.wy.agent.core.session;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

public class SessionManager {
    private static final Logger log = LoggerFactory.getLogger(SessionManager.class);

    private final Path persistPath;
    private final int maxHistory;
    private final Deque<Message> messages;
    private final String sessionId;

    public SessionManager(Path persistPath, int maxHistory) {
        this.sessionId = UUID.randomUUID().toString().substring(0, 8);
        this.persistPath = persistPath;
        this.maxHistory = maxHistory;
        this.messages = new ArrayDeque<>();
    }

    public void append(Message message) {
        messages.addLast(message);
        while (messages.size() > maxHistory * 2) {
            messages.pollFirst();
        }
    }

    public List<Message> getHistory() {
        return List.copyOf(messages);
    }

    public String getSessionId() { return sessionId; }

    public void save() {
        try {
            Files.createDirectories(persistPath.getParent());
            StringBuilder sb = new StringBuilder();
            sb.append("[").append("\n");
            for (Message msg : messages) {
                sb.append("  {\"role\":\"").append(msg.getRole().name().toLowerCase())
                  .append("\",\"content\":\"").append(escapeJson(msg.getContent()))
                  .append("\"},\n");
            }
            if (!messages.isEmpty()) sb.setLength(sb.length() - 2);
            sb.append("\n]");
            Files.writeString(persistPath, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("Failed to persist session: {}", e.getMessage());
        }
    }

    public void load() {
        if (!Files.exists(persistPath)) return;
        try {
            String content = Files.readString(persistPath, StandardCharsets.UTF_8);
            String[] entries = content.split("\\},\\s*\\{");
            for (String entry : entries) {
                String role = extractJsonValue(entry, "role");
                String text = extractJsonValue(entry, "content");
                if (role != null && text != null) {
                    Message.Role r = switch (role) {
                        case "user" -> Message.Role.USER;
                        case "assistant" -> Message.Role.ASSISTANT;
                        case "system" -> Message.Role.SYSTEM;
                        default -> null;
                    };
                    if (r != null) messages.addLast(new Message(r, text));
                }
            }
        } catch (IOException e) {
            log.error("Failed to load session: {}", e.getMessage());
        }
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }

    private String extractJsonValue(String json, String key) {
        int idx = json.indexOf("\"" + key + "\"");
        if (idx < 0) return null;
        int colon = json.indexOf(":", idx);
        if (colon < 0) return null;
        int start = json.indexOf("\"", colon + 1);
        if (start < 0) return null;
        int end = start + 1;
        while (end < json.length() && !(json.charAt(end) == '"' && json.charAt(end - 1) != '\\')) {
            end++;
        }
        if (end >= json.length()) return null;
        String raw = json.substring(start + 1, end);
        return raw.replace("\\\"", "\"").replace("\\n", "\n").replace("\\\\", "\\");
    }
}
