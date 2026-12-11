package cyberbantay;

/**
 * ROUTER - the dorm Wi-Fi router. Attacked by Kapreforce (brute force) and DDoSwende (DDoS).
 *
 * OOP: Inheritance - a Router IS A Device, so it gets the name, integrity, status,
 * takeDamage() and repair() from Device without writing them again.
 * OOP: Polymorphism - it gives its OWN answer to damagedStatus().
 */
public class Router extends Device {

    public Router(String name) {
        super(name); // the Device constructor stores the name
    }

    /** A flood (DDoSwende) knocks the router OFFLINE; a guessed password lets the attacker HIJACK it. */
    @Override
    protected String damagedStatus(Halimaw halimaw) {
        return halimaw == Halimaw.DDOSWENDE ? "OFFLINE" : "HIJACKED";
    }
}
