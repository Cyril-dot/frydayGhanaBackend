package com.frydayBackend.fryday.web.backend.exception;

public class RateLimitException extends RuntimeException {
    public RateLimitException(String message) { super(message); }
}
