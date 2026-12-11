package cyberbantay;

/**
 * GADGET - a phone, tablet or other device in the dorm (there are five).
 * Attacked by Tikbalink (phishing) and Manananggalware (malware).
 *
 * OOP: Inheritance (extends Device) and Polymorphism (its own damagedStatus()).
 */
public class Gadget extends Device {

    public Gadget(String name) {
        super(name);
    }

    /** Malware makes it INFECTED; phishing steals the owner's account (ACCOUNT STOLEN). */
    @Override
    protected String damagedStatus(Halimaw halimaw) {
        return halimaw == Halimaw.MANANANGGALWARE ? "INFECTED" : "ACCOUNT STOLEN";
    }
}
