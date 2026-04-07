package com.canteengo.print;

import lombok.extern.slf4j.Slf4j;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

@Slf4j
public class UsbPrinterConnection implements PrinterConnection {

    private final String devicePath;
    private FileOutputStream outputStream;

    public UsbPrinterConnection(String devicePath) {
        this.devicePath = devicePath;
    }

    @Override
    public void send(byte[] data) throws PrinterConnectionException {
        if (outputStream == null) {
            connect();
        }
        try {
            outputStream.write(data);
            outputStream.flush();
        } catch (IOException e) {
            throw new PrinterConnectionException("Failed to send data to USB printer", e);
        }
    }

    @Override
    public void close() {
        if (outputStream != null) {
            try {
                outputStream.close();
            } catch (IOException e) {
                log.warn("Failed to close USB printer output stream: {}", e.getMessage());
            }
        }
    }

    @Override
    public boolean isConnected() {
        return outputStream != null;
    }

    private void connect() throws PrinterConnectionException {
        try {
            outputStream = new FileOutputStream(devicePath);
        } catch (FileNotFoundException e) {
            throw new PrinterConnectionException("USB printer device not found: " + devicePath);
        }
    }
}
