package com.lingotrack.service;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Reads the size from the header of an ordinary lossy WebP file. Java itself cannot open this format. */
record WebpSize(int width, int height) {

    private static final int FORMAT = 12;
    private static final int START_CODE = 23;
    private static final int WIDTH = 26;
    private static final int HEIGHT = 28;
    private static final int SIZE_BITS = 0x3FFF;

    static WebpSize of(byte[] file) {
        ByteBuffer content = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        boolean lossy = content.getInt(FORMAT) == ByteBuffer.wrap("VP8 ".getBytes()).order(ByteOrder.LITTLE_ENDIAN)
                .getInt();
        boolean hasStartCode = (content.getInt(START_CODE) & 0xFFFFFF) == 0x2A019D;
        if (!lossy || !hasStartCode) {
            throw new IllegalArgumentException("Not a lossy WebP file");
        }
        return new WebpSize(content.getShort(WIDTH) & SIZE_BITS, content.getShort(HEIGHT) & SIZE_BITS);
    }
}
