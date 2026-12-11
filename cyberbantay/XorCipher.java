package cyberbantay;

/**
 * XOR CIPHER - combines each character with the key using the XOR (^) operator.
 *
 * XOR compares two numbers bit by bit: 1 when the bits are different, 0 when they are the same.
 * The useful trick: doing XOR twice with the same key gives back the original.
 *     'A' ^ 'k' = 42      and      42 ^ 'k' = 'A'
 * So the same operation both encrypts and decrypts.
 *
 * The result is written as hexadecimal (two digits per character, e.g. "2a"),
 * because XOR can produce characters that cannot be printed.
 *
 * OOP: Polymorphism - its own version of encrypt() and decrypt() from CipherStrategy.
 */
public class XorCipher implements CipherStrategy {

    @Override
    public String getName() {
        return "XOR";
    }

    @Override
    public String getKeyHint() {
        return "any text; exact letters and case matter";
    }

    /** XORs each character with the matching key character (the key repeats), then writes it as hex. */
    @Override
    public String encrypt(String text, String key) {
        checkKey(key);
        if (text.chars().anyMatch(c -> c > 255)) {
            throw new IllegalArgumentException("XOR only supports basic Latin text");
        }
        StringBuilder hex = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            // i % key.length() makes the key repeat: k3yk3yk3y...
            hex.append(String.format("%02x", text.charAt(i) ^ key.charAt(i % key.length())));
        }
        return hex.toString();
    }

    /** Reads the hex two digits at a time and XORs each value with the key again to get the text back. */
    @Override
    public String decrypt(String hex, String key) {
        checkKey(key);
        if (hex.length() % 2 != 0 || !hex.matches("[0-9a-fA-F]*")) {
            throw new IllegalArgumentException("XOR ciphertext must be hex digits");
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < hex.length(); i += 2) {
            int code = Integer.parseInt(hex.substring(i, i + 2), 16); // "2a" -> 42
            out.append((char) (code ^ key.charAt(i / 2 % key.length())));
        }
        return out.toString();
    }

    /** Two hex digits can only hold values up to 255, so the key must be basic Latin characters and not empty. */
    private static void checkKey(String key) {
        if (key.isEmpty() || key.chars().anyMatch(c -> c > 255)) {
            throw new IllegalArgumentException("XOR key must be non-empty basic Latin text");
        }
    }
}
