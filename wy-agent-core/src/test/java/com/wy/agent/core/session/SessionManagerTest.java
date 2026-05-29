package com.wy.agent.core.session;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SessionManagerTest {

    @Test
    void shouldAppendMessagesAndMaintainOrder(@TempDir Path tempDir) {
        SessionManager manager = new SessionManager(tempDir.resolve("test-session.json"), 100);
        manager.append(Message.userMessage("hello"));
        manager.append(Message.assistantMessage("hi there"));

        List<Message> history = manager.getHistory();
        assertEquals(2, history.size());
        assertEquals(Message.Role.USER, history.get(0).getRole());
        assertEquals("hello", history.get(0).getContent());
        assertEquals(Message.Role.ASSISTANT, history.get(1).getRole());
    }

    @Test
    void shouldRespectMaxHistoryLimit(@TempDir Path tempDir) {
        SessionManager manager = new SessionManager(tempDir.resolve("limited.json"), 3);
        for (int i = 0; i < 10; i++) {
            manager.append(Message.userMessage("msg " + i));
            manager.append(Message.assistantMessage("resp " + i));
        }
        assertTrue(manager.getHistory().size() <= 6);
    }

    @Test
    void shouldPersistAndRestoreSession(@TempDir Path tempDir) {
        Path path = tempDir.resolve("session.json");
        SessionManager writer = new SessionManager(path, 100);
        writer.append(Message.userMessage("test"));
        writer.save();

        SessionManager reader = new SessionManager(path, 100);
        reader.load();
        assertEquals(1, reader.getHistory().size());
        assertEquals("test", reader.getHistory().get(0).getContent());
    }
}
