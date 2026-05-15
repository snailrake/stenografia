package ru.wb.fintech.bank.steg;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

final class ImageUtil {
    private ImageUtil() {
    }

    static BufferedImage readRgbImage(Path path) throws IOException {
        BufferedImage input = ImageIO.read(path.toFile());
        if (input == null) {
            throw new IOException("Failed to read image (supported: png/jpg): " + path);
        }

        BufferedImage rgb = new BufferedImage(input.getWidth(), input.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        try {
            g.setComposite(AlphaComposite.Src);
            g.drawImage(input, 0, 0, null);
        } finally {
            g.dispose();
        }
        return rgb;
    }

    static void writePng(Path path, BufferedImage image) throws IOException {
        boolean ok = ImageIO.write(image, "png", path.toFile());
        if (!ok) {
            throw new IOException("Failed to write PNG: " + path);
        }
    }
}
