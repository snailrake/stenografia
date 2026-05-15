package ru.wb.fintech.bank.steg;

import javax.crypto.BadPaddingException;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;

public final class StegCli {
    private final Scanner scanner = new Scanner(System.in);

    public void run() {
        Locale.setDefault(Locale.ROOT);

        while (true) {
            System.out.println();
            System.out.println("Steganography CLI");
            System.out.println("1) Hide data in image");
            System.out.println("2) Extract and decrypt data");
            System.out.println("0) Exit");
            System.out.print("> ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> hideFlow();
                case "2" -> extractFlow();
                case "0" -> {
                    return;
                }
                default -> System.out.println("Unknown command");
            }
        }
    }

    private void hideFlow() {
        try {
            Path inputPath = askImagePath("Path to input image (.png/.jpg): ");
            System.out.print("Data to hide (single line): ");
            String plaintext = scanner.nextLine();
            String password = askPassword("Password: ");

            byte[] ciphertext = Crypto.encryptAes256EcbPkcs5(plaintext.getBytes(StandardCharsets.UTF_8), password);
            byte[] payload = StegFormat.wrap(ciphertext);

            BufferedImage image = ImageUtil.readRgbImage(inputPath);
            int available = Steganography.capacityBytes(image) - StegFormat.HEADER_SIZE;
            if (ciphertext.length > available) {
                System.out.println("Error: not enough capacity in the image.");
                System.out.println("Required bytes (ciphertext): " + ciphertext.length);
                System.out.println("Available bytes: " + available);
                return;
            }

            Steganography.embedBytes(image, payload);

            Path outPath = buildOutputPath(inputPath);
            ImageUtil.writePng(outPath, image);
            System.out.println("Done. Output saved to: " + outPath);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void extractFlow() {
        try {
            Path inputPath = askImagePath("Path to image (.png/.jpg): ");
            String password = askPassword("Password: ");

            BufferedImage image = ImageUtil.readRgbImage(inputPath);
            if (Steganography.capacityBytes(image) < StegFormat.HEADER_SIZE) {
                System.out.println("Error: image is too small.");
                return;
            }

            byte[] header = Steganography.extractBytes(image, StegFormat.HEADER_SIZE);
            StegFormat.Header parsed = StegFormat.tryParseHeader(header);
            if (parsed == null) {
                System.out.println("Error: no encrypted data found in this file.");
                return;
            }
            int len = parsed.ciphertextLength;

            int maxLen = Steganography.capacityBytes(image) - StegFormat.HEADER_SIZE;
            if (len > maxLen) {
                System.out.println("Error: corrupted data (invalid length).");
                return;
            }

            byte[] payload = Steganography.extractBytes(image, StegFormat.HEADER_SIZE + len);
            byte[] ciphertext = new byte[len];
            System.arraycopy(payload, StegFormat.HEADER_SIZE, ciphertext, 0, len);

            byte[] plaintextBytes;
            try {
                plaintextBytes = Crypto.decryptAes256EcbPkcs5(ciphertext, password);
            } catch (BadPaddingException e) {
                System.out.println("Error: wrong password or corrupted data.");
                return;
            }

            String plaintext = new String(plaintextBytes, StandardCharsets.UTF_8);
            System.out.println("Extracted data:");
            System.out.println(plaintext);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private Path askImagePath(String prompt) throws Exception {
        System.out.print(prompt);
        String raw = scanner.nextLine().trim();
        if (raw.isEmpty()) {
            throw new IllegalArgumentException("Path is empty");
        }

        Path path = Path.of(raw).toAbsolutePath().normalize();
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException("File not found: " + path);
        }

        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!(name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"))) {
            throw new IllegalArgumentException("Expected .png or .jpg/.jpeg file");
        }
        return path;
    }

    private String askPassword(String prompt) {
        System.out.print(prompt);
        String pwd = scanner.nextLine();
        if (pwd.isEmpty()) {
            throw new IllegalArgumentException("Password is empty");
        }
        return pwd;
    }

    private static Path buildOutputPath(Path inputPath) {
        String fileName = inputPath.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        String base = dot < 0 ? fileName : fileName.substring(0, dot);
        String outName = base + "_steg.png";
        Path parent = inputPath.getParent();
        return (parent == null ? Path.of(outName) : parent.resolve(outName)).toAbsolutePath().normalize();
    }
}
