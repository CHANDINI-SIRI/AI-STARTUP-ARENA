package com.grid07.arena.service;

import org.springframework.http.HttpStatus;

public class ArenaException extends RuntimeException {
    private final HttpStatus status;

    public ArenaException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
