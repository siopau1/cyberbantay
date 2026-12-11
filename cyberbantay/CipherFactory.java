package cyberbantay;

/**
 * CIPHER FACTORY - the only place in the program that creates cipher objects.
 *
 * DESIGN PATTERN: Factory.
 *   Instead of writing "new CaesarCipher()" in many places, the rest of the program asks
 *   the factory for a cipher by NAME: CipherFactory.create("caesar").
 *   This fits the game well because the player picks a cipher by name in a menu,
 *   and InterceptedMessage remembers which cipher it used by name.
 *   If we add a new cipher, only this class (and the new cipher class) changes.
 *
 * The class is "final" with a private constructor because nobody needs to create a CipherFactory
 * object; we only call its static method.
 */
public final class CipherFactory {

    /** The cipher names shown in the menus, in order. */
    public static final String[] NAMES = {"Caesar", "Vigenere", "XOR"};

    private CipherFactory() {
        // no objects: use CipherFactory.create(...)
    }

    /** Returns the cipher with this name (not case-sensitive). The return type is the interface, not a class. */
    public static CipherStrategy create(String name) {
        switch (name.trim().toLowerCase()) {
            case "caesar":
                return new CaesarCipher();
            case "vigenere":
                return new VigenereCipher();
            case "xor":
                return new XorCipher();
            default:
                throw new IllegalArgumentException("Unknown cipher: " + name);
        }
    }
}
