package com.wy.agent.cli;

import picocli.CommandLine;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WyAgentCliTest {

    @Test
    void shouldParseModelOption() {
        WyAgentCli cli = new WyAgentCli();
        CommandLine cmd = new CommandLine(cli);
        cmd.parseArgs("--model", "claude", "list files");
        assertEquals("claude", cli.model);
        assertEquals("list files", cli.query);
    }

    @Test
    void shouldParseYesOption() {
        WyAgentCli cli = new WyAgentCli();
        CommandLine cmd = new CommandLine(cli);
        cmd.parseArgs("-y", "run deploy");
        assertTrue(cli.yes);
    }
}
