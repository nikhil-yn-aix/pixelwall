package dev.pixelwall.canvas;

public class CooldownException extends RuntimeException {

    private final long retryAfterSeconds;

    public CooldownException(long retryAfterSeconds) {
        super("Slow down, you can paint again in " + retryAfterSeconds + "s");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
