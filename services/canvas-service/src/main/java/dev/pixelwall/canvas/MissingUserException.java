package dev.pixelwall.canvas;

public class MissingUserException extends RuntimeException {

    public MissingUserException() {
        super("Log in to paint");
    }
}
