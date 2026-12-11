package cyberbantay;

/**
 * CIPHER STRATEGY - the interface every cipher follows.
 *
 * DESIGN PATTERN: Strategy.
 *   A "strategy" is one of several interchangeable ways to do the same job.
 *   Here the job is "encrypt and decrypt text", and the three strategies are
 *   CaesarCipher, VigenereCipher and XorCipher.
 *   Code that uses a cipher (the Cipher Toolkit and InterceptedMessage) only knows this
 *   interface, so it works with ANY cipher without knowing which one is inside.
 *   To add a new cipher, we write one new class that implements this interface.
 *
 * OOP: Abstraction - the interface says WHAT a cipher can do, not HOW.
 *
 * Rule for every cipher: decrypt(encrypt(text, key), key) gives back the original text.
 * A bad key throws IllegalArgumentException.
 */
public interface CipherStrategy {

    /** The cipher's name, e.g. "Caesar". */
    String getName();

    /** Tells the player what kind of key to type, e.g. "a number from 0 to 25". */
    String getKeyHint();

    /** Turns readable text into secret text using the key. */
    String encrypt(String text, String key);

    /** Turns secret text back into readable text using the same key. */
    String decrypt(String text, String key);
}
