package cyberbantay;

/**
 * VIGENERE CIPHER - like Caesar, but every letter gets a DIFFERENT shift taken from a keyword.
 *
 * The key letters become shifts: A = 0, B = 1, C = 2, ... Z = 25.
 * Example with the key "ABC": the 1st letter moves 0, the 2nd moves 1, the 3rd moves 2,
 * then the key repeats (4th moves 0, 5th moves 1, ...).
 *
 * Because the same letter can turn into different letters, frequency analysis does not work on it.
 * That is why it was called "the unbreakable cipher" for centuries.
 *
 * OOP: Polymorphism - its own version of encrypt() and decrypt() from CipherStrategy.
 */
public class VigenereCipher implements CipherStrategy {

    @Override
    public String getName() {
        return "Vigenere";
    }

    @Override
    public String getKeyHint() {
        return "a word made of letters only";
    }

    @Override
    public String encrypt(String text, String key) {
        return transform(text, parseKey(key), 1);
    }

    @Override
    public String decrypt(String text, String key) {
        return transform(text, parseKey(key), -1);
    }

    /**
     * Does the real work for both directions: direction is 1 to encrypt, -1 to decrypt.
     * The key only moves forward on letters, so spaces and punctuation do not use up key letters.
     */
    private static String transform(String text, String key, int direction) {
        StringBuilder out = new StringBuilder();
        int k = 0; // which key letter to use next
        for (char c : text.toCharArray()) {
            if (Character.isLetter(c) && c < 128) {
                // The key letter's position in the alphabet is the shift (A = 0 ... Z = 25).
                int shift = direction * (key.charAt(k++ % key.length()) - 'A');
                // Reuse Caesar's shift for one letter; (shift + 26) % 26 turns a backward shift into a forward one.
                c = CaesarCipher.shift(String.valueOf(c), (shift + 26) % 26).charAt(0);
            }
            out.append(c);
        }
        return out.toString();
    }

    /** The key must be letters only. It is changed to uppercase so "visayas" and "VISAYAS" work the same. */
    private static String parseKey(String key) {
        String clean = key.trim().toUpperCase();
        if (!clean.matches("[A-Z]+")) {
            throw new IllegalArgumentException("Vigenere key must contain letters only");
        }
        return clean;
    }
}
