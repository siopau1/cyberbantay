package cyberbantay;

import java.util.Random;

/**
 * INTERCEPTED MESSAGE - a coded message from the halimaw that appears in the dorm group chat.
 *
 * It says which halimaw will attack the most tonight. If the player decrypts it,
 * that halimaw is half as likely to get in tonight.
 * Each message comes with a hint, so it can always be solved:
 *   - Caesar: no key given; use frequency analysis.
 *   - Vigenere: the key is a riddle with a Filipino answer (VISAYAS, MIAGAO, ...).
 *   - XOR: the key is written in the hint ("a sticky note under the router").
 *
 * OOP: Encapsulation - the real message (plaintext) is private, and getPlaintext()
 * refuses to show it until the player has solved it.
 * It implements Serializable so it can be saved together with the game.
 */
public class InterceptedMessage implements java.io.Serializable {

    /** Vigenere keys and their riddles: {key, hint}. */
    private static final String[][] VIGENERE_KEYS = {
        {"VISAYAS", "the island group where UP Visayas stands"},
        {"MANILA", "the capital of the Philippines"},
        {"ADOBO", "the dish many call the national dish"},
        {"BANTAY", "the Filipino word for guard"},
        {"MIAGAO", "the town where UP Visayas has its main campus"},
    };

    /** XOR keys; the hint shows the key directly. */
    private static final String[] XOR_KEYS = {"k3y", "h4ck3r", "b4ntay"};

    private final String cipherName;   // which cipher was used, e.g. "Vigenere"
    private final String plaintext;    // the real message (kept secret until solved)
    private final String ciphertext;   // what the player sees
    private final String hint;         // a clue about the key
    private boolean solved;            // true once the player decrypts it

    /** Encrypts the message right away with the given cipher and key. */
    public InterceptedMessage(String cipherName, String plaintext, String key, String hint) {
        this.cipherName = cipherName;
        this.plaintext = plaintext;
        this.hint = hint;
        ciphertext = CipherFactory.create(cipherName).encrypt(plaintext, key); // uses the Factory
    }

    /** Builds tonight's message about a halimaw, using a random cipher (1 of 3) and a fair hint. */
    public static InterceptedMessage create(Halimaw halimaw, Random random) {
        String text = "Brothers, tonight we " + halimaw.getIntel()
                + ". The new student does not know how to protect the dorm yet. Wait for midnight.";
        int pick = random.nextInt(3); // 0 = Caesar, 1 = Vigenere, 2 = XOR
        if (pick == 0) {
            String key = String.valueOf(1 + random.nextInt(25)); // 1 to 25 (0 would not change anything)
            return new InterceptedMessage("Caesar", text, key, "Caesar cipher, key unknown. Try frequency analysis.");
        }
        if (pick == 1) {
            String[] key = VIGENERE_KEYS[random.nextInt(VIGENERE_KEYS.length)];
            return new InterceptedMessage("Vigenere", text, key[0], "Vigenere cipher. The key is " + key[1] + ".");
        }
        String key = XOR_KEYS[random.nextInt(XOR_KEYS.length)];
        return new InterceptedMessage("XOR", text, key, "XOR cipher. The key was on a sticky note under the router: " + key);
    }

    /** Decrypts with the player's guess. If the result matches the real message, it is solved. */
    public String tryDecrypt(String cipher, String key) {
        String result = CipherFactory.create(cipher).decrypt(ciphertext, key);
        if (result.equals(plaintext)) {
            solved = true;
        }
        return result;
    }

    /** The real message, only after it is solved. */
    public String getPlaintext() {
        if (!solved) {
            throw new IllegalStateException("The message has not been decrypted yet");
        }
        return plaintext;
    }

    public String getCipherName() {
        return cipherName;
    }

    public String getCiphertext() {
        return ciphertext;
    }

    public String getHint() {
        return hint;
    }

    public boolean isSolved() {
        return solved;
    }
}
