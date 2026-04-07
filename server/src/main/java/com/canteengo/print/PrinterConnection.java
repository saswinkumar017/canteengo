package com.canteengo.print;

public interface PrinterConnection {
    void send(byte[] data) throws PrinterConnectionException;
    void close();
    boolean isConnected();
}
