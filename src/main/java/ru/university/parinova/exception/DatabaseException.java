package ru.university.parinova.exception;

public class DatabaseException extends BusinessException {
    public DatabaseException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}