package ru.svifty7.dota2bot.exception;

public class RateLimitException extends RuntimeException {
    public RateLimitException() {
        super("Too many requests");
    }
}
