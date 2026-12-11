package cyberbantay;

/**
 * DEVICE - any device in the dorm: the Wi-Fi Router, the Laptop, or a Gadget.
 *
 * Integrity is the device's health: 100 = safe, 0 = destroyed.
 * Status is a word the player sees, like "OK", "OFFLINE" or "INFECTED".
 *
 * OOP: Abstraction - this class is ABSTRACT, so we can never create a plain "Device".
 *   We can only create a Router, a Laptop or a Gadget.
 * OOP: Inheritance - Router, Laptop and Gadget extend this class and share all of its code.
 * OOP: Polymorphism - damagedStatus() is abstract: each subclass answers it differently.
 * OOP: Encapsulation - integrity and status are private. They can only change through
 *   takeDamage() and repair(), which keep integrity between 0 and 100.
 *
 * It implements Serializable so it can be saved to a file together with the game.
 */
public abstract class Device implements java.io.Serializable {

    private final String name;      // e.g. "Laptop"; never changes, so it is final
    private int integrity = 100;    // every device starts fully safe
    private String status = "OK";

    /** Protected: only subclasses (Router, Laptop, Gadget) can call this. */
    protected Device(String name) {
        this.name = name;
    }

    /**
     * What this kind of device shows after a halimaw gets in, e.g. "OFFLINE".
     * Abstract: there is no body here; every subclass must write its own.
     */
    protected abstract String damagedStatus(Halimaw halimaw);

    /** A halimaw got in: lose integrity (never below 0) and change the status. */
    public void takeDamage(Halimaw halimaw, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Damage cannot be negative");
        }
        integrity = Math.max(0, integrity - amount);
        status = damagedStatus(halimaw); // calls the subclass's version (polymorphism)
    }

    /** The right fix was used: get integrity back (never above 100). */
    public void repair(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Repair cannot be negative");
        }
        integrity = Math.min(100, integrity + amount);
        // Fully healed means "OK"; still hurt from an earlier, unfixed attack means "DAMAGED".
        status = integrity == 100 ? "OK" : "DAMAGED";
    }

    // ----- getters: other classes can READ these values but not change them -----

    public String getName() {
        return name;
    }

    public int getIntegrity() {
        return integrity;
    }

    public String getStatus() {
        return status;
    }
}
