package com.cereal_management.exception;

public class ReadOnlyExportException extends RuntimeException {

    public ReadOnlyExportException(String message) {
        super(message);
    }
}
