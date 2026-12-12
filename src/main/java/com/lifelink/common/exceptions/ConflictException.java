package com.lifelink.common.exceptions;

/** A request that is well-formed but conflicts with the current state of the resource. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
