package cyberbantay;

/**
 * LAPTOP - the player's laptop, which holds the final project and its database.
 * Attacked by Mangkukulock (ransomware) and SQLigbin (SQL injection).
 * If its integrity reaches 0, the game is lost.
 *
 * OOP: Inheritance (extends Device) and Polymorphism (its own damagedStatus()).
 */
public class Laptop extends Device {

    public Laptop(String name) {
        super(name);
    }

    /** Ransomware locks the files (ENCRYPTED); SQL injection steals data (DATA LEAKED). */
    @Override
    protected String damagedStatus(Halimaw halimaw) {
        return halimaw == Halimaw.MANGKUKULOCK ? "ENCRYPTED" : "DATA LEAKED";
    }
}
