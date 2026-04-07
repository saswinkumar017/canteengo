package com.canteengo.print;

public class PrinterConnectionException extends RuntimeException {
    public PrinterConnectionException(String message) {
        super(message);
    }

    public PrinterConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
