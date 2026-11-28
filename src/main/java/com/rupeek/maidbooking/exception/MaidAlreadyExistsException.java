package com.rupeek.maidbooking.exception;

public class MaidAlreadyExistsException extends RuntimeException {
    public MaidAlreadyExistsException(String maidId) {
        super("Maid already exists: " + maidId);
    }
}
