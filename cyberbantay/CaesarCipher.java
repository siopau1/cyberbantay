package cyberbantay;

/**
 * CAESAR CIPHER - shifts every letter by the same number.
 *
 * Example with key 3: A -> D, B -> E, ..., X -> A, Y -> B, Z -> C.
 * "HELLO" becomes "KHOOR". Spaces, numbers and punctuation stay the same.
 *
 * It can also CRACK itself (find the key without knowing it) using frequency analysis:
 * English text uses some letters (E, T, A) much more than others (Z, Q, X).
 *
 * OOP: Polymorphism - this class gives its own version of encrypt() and decrypt()
 * from the CipherStrategy interface.
 */
public class CaesarCipher implements CipherStrategy {

    /** How often each letter A to Z appears in normal English, in percent. E is the most common (12.7%). */
    private static final double[] ENGLISH = {
        8.167, 1.492, 2.782, 4.253, 12.702, 2.228, 2.015, 6.094, 6.966, 0.153,
        0.772, 4.025, 2.406, 6.749, 7.507, 1.929, 0.095, 5.987, 6.327, 9.056,
        2.758, 0.978, 2.360, 0.150, 1.974, 0.074
    };

    @Override
    public String getName() {
        return "Caesar";
    }

    @Override
    public String getKeyHint() {
        return "a number from 0 to 25";
    }

    /** Shifts every letter forward by the key. */
    @Override
    public String encrypt(String text, String key) {
        return shift(text, parseKey(key));
    }

    /** Shifting forward by (26 - key) is the same as shifting back by key, so this undoes encrypt(). */
    @Override
    public String decrypt(String text, String key) {
        return shift(text, 26 - parseKey(key));
    }

    /**
     * Moves every letter forward by "amount" places, wrapping from Z back to A.
     * Uppercase stays uppercase, lowercase stays lowercase, and other characters are kept as they are.
     * Also used by VigenereCipher, which shifts one letter at a time.
     */
    static String shift(String text, int amount) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                // c - 'A' turns the letter into 0..25; % 26 wraps around; + 'A' turns it back into a letter
                c = (char) ('A' + (c - 'A' + amount) % 26);
            } else if (c >= 'a' && c <= 'z') {
                c = (char) ('a' + (c - 'a' + amount) % 26);
            }
            out.append(c);
        }
        return out.toString();
    }

    /** Turns the typed key into a number from 0 to 25, or throws an error for anything else. */
    private static int parseKey(String key) {
        try {
            int value = Integer.parseInt(key.trim());
            if (value >= 0 && value <= 25) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // not a number: falls through to the error below
        }
        throw new IllegalArgumentException("Caesar key must be a number from 0 to 25");
    }

    /**
     * FREQUENCY ANALYSIS: finds the most likely key without knowing it.
     * It tries all 26 keys, and keeps the one whose result looks the most like English.
     */
    public static int crack(String ciphertext) {
        if (ciphertext.chars().noneMatch(Character::isLetter)) {
            throw new IllegalArgumentException("The text has no letters to analyze");
        }
        int bestKey = 0;
        for (int key = 1; key < 26; key++) {
            // Decrypt with this key and compare its score with the best key so far (lower is better).
            if (score(shift(ciphertext, 26 - key)) < score(shift(ciphertext, 26 - bestKey))) {
                bestKey = key;
            }
        }
        return bestKey;
    }

    /**
     * CHI-SQUARED score: how far the text's letter counts are from normal English.
     * For each letter: (how many we counted - how many English would have)^2 / how many English would have.
     * Real English gives a small number; gibberish gives a big one.
     */
    static double score(String text) {
        // Step 1: count each letter A to Z.
        int[] counts = new int[26];
        int total = 0;
        for (char c : text.toUpperCase().toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                counts[c - 'A']++;
                total++;
            }
        }
        // Step 2: add up the chi-squared difference for every letter.
        double sum = 0;
        for (int i = 0; i < 26; i++) {
            double expected = total * ENGLISH[i] / 100;
            sum += (counts[i] - expected) * (counts[i] - expected) / expected;
        }
        return sum;
    }
}
