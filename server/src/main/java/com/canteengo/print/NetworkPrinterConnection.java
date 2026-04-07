package com.canteengo.print;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;

@Slf4j
public class NetworkPrinterConnection implements PrinterConnection {

    private final String host;
    private final int port;
    private static final int DEFAULT_TIMEOUT_MS = 5000;
    private Socket socket;

    public NetworkPrinterConnection(String host, int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public void send(byte[] data) throws PrinterConnectionException {
        if (socket == null || !socket.isConnected()) {
            connect();
        }
        try {
            socket.getOutputStream().write(data);
            socket.getOutputStream().flush();
        } catch (IOException e) {
            throw new PrinterConnectionException("Failed to send data to printer", e);
        }
    }

    @Override
    public void close() {
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException e) {
                log.warn("Failed to close printer socket: {}", e.getMessage());
            }
        }
    }

    @Override
    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    private void connect() throws PrinterConnectionException {
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), DEFAULT_TIMEOUT_MS);
            socket.setSoTimeout(DEFAULT_TIMEOUT_MS);
        } catch (SocketTimeoutException e) {
            throw new PrinterConnectionException("Printer connection timed out: " + host + ":" + port);
        } catch (IOException e) {
            throw new PrinterConnectionException("Cannot connect to printer: " + host + ":" + port, e);
        }
    }
}
