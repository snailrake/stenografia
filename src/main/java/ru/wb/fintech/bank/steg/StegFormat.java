package ru.wb.fintech.bank.steg;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

final class StegFormat {
    private static final byte[] MAGIC = new byte[]{'S', 'T', 'E', 'G'};
    static final int HEADER_SIZE = 8; // MAGIC (4) + LEN (4)

    private StegFormat() {
    }

    static final class Header {
        final int ciphertextLength;

        private Header(int ciphertextLength) {
            this.ciphertextLength = ciphertextLength;
        }
    }

    static byte[] wrap(byte[] ciphertext) {
        ByteBuffer buffer = ByteBuffer.allocate(HEADER_SIZE + ciphertext.length).order(ByteOrder.BIG_ENDIAN);
        buffer.put(MAGIC);
        buffer.putInt(ciphertext.length);
        buffer.put(ciphertext);
        return buffer.array();
    }

    static Header tryParseHeader(byte[] header) {
        if (header.length != HEADER_SIZE) {
            throw new IllegalArgumentException("Invalid header size");
        }
        if (!Arrays.equals(Arrays.copyOfRange(header, 0, 4), MAGIC)) {
            return null;
        }
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        buffer.position(4);
        int len = buffer.getInt();
        if (len < 0) {
            throw new IllegalArgumentException("Corrupted data (negative length)");
        }
        return new Header(len);
    }
}
