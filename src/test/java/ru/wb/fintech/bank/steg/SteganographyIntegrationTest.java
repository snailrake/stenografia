package ru.wb.fintech.bank.steg;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import static org.junit.jupiter.api.Assertions.*;

class SteganographyIntegrationTest {

    @Test
    void hideThenExtract_roundTripOk() throws Exception {
        BufferedImage image = new BufferedImage(120, 80, BufferedImage.TYPE_INT_RGB);
        String message = "Привет, мир!";
        String password = "secret";

        byte[] ciphertext = Crypto.encryptAes256EcbPkcs5(message.getBytes(StandardCharsets.UTF_8), password);
        byte[] payload = StegFormat.wrap(ciphertext);

        assertTrue(payload.length <= Steganography.capacityBytes(image));
        Steganography.embedBytes(image, payload);

        byte[] header = Steganography.extractBytes(image, StegFormat.HEADER_SIZE);
        StegFormat.Header parsed = StegFormat.tryParseHeader(header);
        assertNotNull(parsed);
        int len = parsed.ciphertextLength;
        assertEquals(ciphertext.length, len);

        byte[] full = Steganography.extractBytes(image, StegFormat.HEADER_SIZE + len);
        byte[] extractedCiphertext = new byte[len];
        System.arraycopy(full, StegFormat.HEADER_SIZE, extractedCiphertext, 0, len);

        byte[] plaintext = Crypto.decryptAes256EcbPkcs5(extractedCiphertext, password);
        assertEquals(message, new String(plaintext, StandardCharsets.UTF_8));
    }

    @Test
    void extractFromCleanImage_reportsNoData() {
        BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        byte[] header = Steganography.extractBytes(image, StegFormat.HEADER_SIZE);
        assertNull(StegFormat.tryParseHeader(header));
    }

    @Test
    void decryptWithWrongPassword_fails() throws Exception {
        BufferedImage image = new BufferedImage(50, 50, BufferedImage.TYPE_INT_RGB);
        String message = "data";
        String password = "p1";

        byte[] ciphertext = Crypto.encryptAes256EcbPkcs5(message.getBytes(StandardCharsets.UTF_8), password);
        Steganography.embedBytes(image, StegFormat.wrap(ciphertext));

        byte[] header = Steganography.extractBytes(image, StegFormat.HEADER_SIZE);
        StegFormat.Header parsed = StegFormat.tryParseHeader(header);
        assertNotNull(parsed);
        int len = parsed.ciphertextLength;
        assertTrue(len > 0);

        byte[] full = Steganography.extractBytes(image, StegFormat.HEADER_SIZE + len);
        byte[] extractedCiphertext = new byte[len];
        System.arraycopy(full, StegFormat.HEADER_SIZE, extractedCiphertext, 0, len);

        assertThrows(GeneralSecurityException.class, () -> Crypto.decryptAes256EcbPkcs5(extractedCiphertext, "wrong"));
    }
}
