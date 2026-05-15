package ru.wb.fintech.bank.steg;

import java.awt.image.BufferedImage;

final class Steganography {
    private Steganography() {
    }

    static int capacityBytes(BufferedImage image) {
        return image.getWidth() * image.getHeight();
    }

    static void embedBytes(BufferedImage image, byte[] payload) {
        int capacity = capacityBytes(image);
        if (payload.length > capacity) {
            throw new IllegalArgumentException("Not enough capacity: need " + payload.length + " bytes, have " + capacity + " bytes");
        }

        int width = image.getWidth();
        for (int i = 0; i < payload.length; i++) {
            int x = i % width;
            int y = i / width;

            int rgb = image.getRGB(x, y);
            int r = (rgb >>> 16) & 0xFF;
            int g = (rgb >>> 8) & 0xFF;
            int b = rgb & 0xFF;

            int value = payload[i] & 0xFF;
            int rBits = (value >>> 5) & 0b111;
            int gBits = (value >>> 2) & 0b111;
            int bBits = value & 0b11;

            r = (r & 0b1111_1000) | rBits;
            g = (g & 0b1111_1000) | gBits;
            b = (b & 0b1111_1100) | bBits;

            int outRgb = (0xFF << 24) | (r << 16) | (g << 8) | b;
            image.setRGB(x, y, outRgb);
        }
    }

    static byte[] extractBytes(BufferedImage image, int count) {
        int capacity = capacityBytes(image);
        if (count < 0 || count > capacity) {
            throw new IllegalArgumentException("Invalid extract length: " + count);
        }

        byte[] out = new byte[count];
        int width = image.getWidth();
        for (int i = 0; i < count; i++) {
            int x = i % width;
            int y = i / width;

            int rgb = image.getRGB(x, y);
            int r = (rgb >>> 16) & 0xFF;
            int g = (rgb >>> 8) & 0xFF;
            int b = rgb & 0xFF;

            int value = 0;
            value |= (r & 0b111) << 5;
            value |= (g & 0b111) << 2;
            value |= (b & 0b11);
            out[i] = (byte) value;
        }
        return out;
    }
}
