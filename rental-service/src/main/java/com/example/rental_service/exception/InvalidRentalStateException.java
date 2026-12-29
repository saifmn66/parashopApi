package com.example.rental_service.exception;

public class InvalidRentalStateException extends RuntimeException {
    public InvalidRentalStateException(String message) {
        super(message);
    }
}
