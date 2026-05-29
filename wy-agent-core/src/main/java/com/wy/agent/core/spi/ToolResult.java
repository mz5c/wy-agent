package com.wy.agent.core.spi;

public class ToolResult {
    private final boolean success;
    private final String data;
    private final String error;
    private final int exitCode;
    private final long durationMs;
    private final boolean confirmationRequired;

    private ToolResult(Builder builder) {
        this.success = builder.success;
        this.data = builder.data;
        this.error = builder.error;
        this.exitCode = builder.exitCode;
        this.durationMs = builder.durationMs;
        this.confirmationRequired = builder.confirmationRequired;
    }

    public boolean isSuccess() { return success; }
    public String getData() { return data; }
    public String getError() { return error; }
    public int getExitCode() { return exitCode; }
    public long getDurationMs() { return durationMs; }
    public boolean isConfirmationRequired() { return confirmationRequired; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private boolean success = true;
        private String data = "";
        private String error = "";
        private int exitCode = 0;
        private long durationMs = 0;
        private boolean confirmationRequired = false;

        public Builder success(boolean success) { this.success = success; return this; }
        public Builder data(String data) { this.data = data; return this; }
        public Builder error(String error) { this.error = error; return this; }
        public Builder exitCode(int exitCode) { this.exitCode = exitCode; return this; }
        public Builder durationMs(long durationMs) { this.durationMs = durationMs; return this; }
        public Builder confirmationRequired(boolean required) { this.confirmationRequired = required; return this; }
        public ToolResult build() { return new ToolResult(this); }
    }
}
