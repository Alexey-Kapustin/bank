package dev.riverbank.accounts.exception;

public class WelcomeGrantException extends IllegalStateException {
    public WelcomeGrantException() {
        super("Welcome grant failed");
    }
}
