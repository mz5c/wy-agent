package com.wy.agent.repl;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReplAppTest {

    @Test
    void shouldDetectBuiltinCommands() {
        assertTrue(ReplApp.isBuiltin("/help"));
        assertTrue(ReplApp.isBuiltin("/exit"));
        assertTrue(ReplApp.isBuiltin("/config set key=value"));
        assertFalse(ReplApp.isBuiltin("normal input"));
        assertFalse(ReplApp.isBuiltin("/"));
    }
}
