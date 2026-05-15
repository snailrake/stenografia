# Steganography CLI

Console Java app that:
- encrypts input text (AES-256, key = SHA-256(password), ECB without IV);
- embeds ciphertext into an image via LSB (3/3/2 bits into R/G/B);
- extracts and decrypts data using the password;
- saves the output image next to the input one.

## Run

From the project root:
1) `./gradlew run`
2) Choose `1` (hide) or `2` (extract).

## JPEG note

The algorithm modifies least significant bits of pixels, so the result is always saved as `*_steg.png` (lossless PNG). Re-saving as JPEG typically destroys embedded data due to lossy compression.
