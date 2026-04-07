package com.canteengo.print;

import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class EscPosBuilder {

    private static final byte[] ESC_INIT = {0x1B, 0x40};
    private static final byte[] ALIGN_LEFT = {0x1B, 0x61, 0x00};
    private static final byte[] ALIGN_CENTER = {0x1B, 0x61, 0x01};
    private static final byte[] ALIGN_RIGHT = {0x1B, 0x61, 0x02};
    private static final byte[] BOLD_ON = {0x1B, 0x45, 0x01};
    private static final byte[] BOLD_OFF = {0x1B, 0x45, 0x00};
    private static final byte[] DOUBLE_HEIGHT_ON = {0x1B, 0x21, 0x10};
    private static final byte[] DOUBLE_HEIGHT_OFF = {0x1B, 0x21, 0x00};
    private static final byte[] LINE_FEED = {0x0A};
    private static final byte[] FEED_5_LINES = {0x1B, 0x64, 0x05};
    private static final byte[] CUT_PAPER = {0x1D, 0x56, 0x41};

    private final ByteArrayOutputStream output = new ByteArrayOutputStream();

    public EscPosBuilder initialize() {
        writeBytes(ESC_INIT);
        return this;
    }

    public EscPosBuilder alignCenter() {
        writeBytes(ALIGN_CENTER);
        return this;
    }

    public EscPosBuilder alignLeft() {
        writeBytes(ALIGN_LEFT);
        return this;
    }

    public EscPosBuilder alignRight() {
        writeBytes(ALIGN_RIGHT);
        return this;
    }

    public EscPosBuilder boldOn() {
        writeBytes(BOLD_ON);
        return this;
    }

    public EscPosBuilder boldOff() {
        writeBytes(BOLD_OFF);
        return this;
    }

    public EscPosBuilder text(String content) {
        writeBytes(content.getBytes(StandardCharsets.UTF_8));
        return this;
    }

    public EscPosBuilder newLine() {
        writeBytes(LINE_FEED);
        return this;
    }

    public EscPosBuilder newLines(int count) {
        for (int i = 0; i < count; i++) {
            writeBytes(LINE_FEED);
        }
        return this;
    }

    public EscPosBuilder separator() {
        writeBytes("--------------------------------\n".getBytes(StandardCharsets.UTF_8));
        return this;
    }

    public EscPosBuilder leftRightText(String left, String right, int lineWidth) {
        int spaces = lineWidth - left.length() - right.length();
        if (spaces < 1) spaces = 1;
        String line = left + " ".repeat(spaces) + right + "\n";
        writeBytes(line.getBytes(StandardCharsets.UTF_8));
        return this;
    }

    public EscPosBuilder qrCode(String content) {
        byte[] data = content.getBytes(StandardCharsets.UTF_8);
        int dataLength = data.length + 3;

        writeBytes(new byte[]{0x1D, 0x28, 0x6B, 0x04, 0x00, 0x31, 0x41, 0x32, 0x00});

        writeBytes(new byte[]{0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x43, 0x06});

        writeBytes(new byte[]{0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x45, 0x30});

        writeBytes(new byte[]{
            0x1D, 0x28, 0x6B,
            (byte) (dataLength & 0xFF),
            (byte) ((dataLength >> 8) & 0xFF),
            0x31, 0x50, 0x30
        });
        writeBytes(data);

        writeBytes(new byte[]{0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x51, 0x30});

        return this;
    }

    public EscPosBuilder feedAndCut() {
        writeBytes(FEED_5_LINES);
        writeBytes(CUT_PAPER);
        return this;
    }

    public String build() {
        byte[] bytes = output.toByteArray();
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private void writeBytes(byte[] bytes) {
        try {
            output.write(bytes);
        } catch (IOException e) {
            throw new RuntimeException("ESC/POS command write failed", e);
        }
    }
}
