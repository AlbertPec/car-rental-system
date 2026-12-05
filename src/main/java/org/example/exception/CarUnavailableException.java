package org.example.exception;

public class CarUnavailableException extends RuntimeException {

    public CarUnavailableException(String message) {
        super(message);
    }
}