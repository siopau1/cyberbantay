package cyberbantay;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;

/**
 * DORM - the place the player protects: its devices, the player's money, the defenses
 * already bought, and the security score. This class holds the main GAME RULES:
 *
 *   - A halimaw gets in 60% of the time, or 20% if the player owns its defense.
 *   - If the player solved tonight's message, the main halimaw's chance is halved.
 *   - When one gets in: the device loses 25 integrity and the score drops by 12.
 *   - The right fix repairs the device (+25 integrity) and gives back 6 points.
 *
 * OOP: Encapsulation - money, score and the list of devices are private.
 *   Other classes must go through methods like buyDefense() and fix(), which follow the rules
 *   (for example, you cannot buy without enough money, and the score stays between 0 and 100).
 * It implements Serializable so it can be saved with the game.
 */
public class Dorm implements java.io.Serializable {

    // ----- the numbers of the game, in one place so they are easy to change -----
    public static final double CHANCE = 0.60;          // chance a halimaw gets in
    public static final double DEFENDED_CHANCE = 0.20; // chance if you own its defense
    public static final int DAMAGE = 25;               // integrity a device loses when hit
    public static final int BREACH_PENALTY = 12;       // points lost when a halimaw gets in
    public static final int FIX_BONUS = 6;             // points back for the right fix

    private final List<Device> devices = new ArrayList<>();
    // EnumSet: a fast set made for enum values; holds the halimaw we own a defense against
    private final EnumSet<Halimaw> defenses = EnumSet.noneOf(Halimaw.class);
    private final Random random;   // shared with Game, so the same seed always gives the same game
    private int money;
    private int score = 100;
    private Halimaw ready;         // the halimaw we were warned about tonight (null if none)

    /** Sets up the dorm: 1 router, 1 laptop and 5 gadgets, all at 100 integrity. */
    public Dorm(Random random) {
        this.random = random;
        devices.add(new Router("Wi-Fi Router"));
        devices.add(new Laptop("Laptop"));
        for (String name : new String[] {"Phone", "Tablet", "Roommate's PC", "Smart TV", "Printer"}) {
            devices.add(new Gadget(name));
        }
        // Note: the list's type is List<Device>, but it holds Routers, Laptops and Gadgets.
        // That works because each of them IS A Device (inheritance).
    }

    /** Adds the nightly allowance. */
    public void addMoney(int amount) {
        money += amount;
    }

    /**
     * Buys the defense against a halimaw.
     * Returns false (and changes nothing) if it is already owned or there is not enough money.
     */
    public boolean buyDefense(Halimaw halimaw) {
        if (defenses.contains(halimaw) || money < halimaw.getPrice()) {
            return false;
        }
        money -= halimaw.getPrice();
        defenses.add(halimaw);
        return true;
    }

    /** True if the player already bought this halimaw's defense. */
    public boolean hasDefense(Halimaw halimaw) {
        return defenses.contains(halimaw);
    }

    /** The chance this halimaw gets in: 60%, or 20% with its defense, and half of that if we were ready for it. */
    public double chance(Halimaw halimaw) {
        double chance = hasDefense(halimaw) ? DEFENDED_CHANCE : CHANCE;
        return halimaw == ready ? chance / 2 : chance;
    }

    /**
     * One attack. Rolls a random number from 0.0 to 1.0: if it is below the chance, the halimaw gets in.
     * Returns the damaged device, or null if the attack was blocked.
     */
    public Device attack(Halimaw halimaw) {
        if (random.nextDouble() >= chance(halimaw)) {
            return null; // blocked
        }
        Device target = pickTarget(halimaw);
        target.takeDamage(halimaw, DAMAGE);
        score = Math.max(0, score - BREACH_PENALTY); // the score never goes below 0
        return target;
    }

    /** Picks a random device of the kind this halimaw attacks (for example, any of the 5 gadgets). */
    private Device pickTarget(Halimaw halimaw) {
        List<Device> options = new ArrayList<>();
        for (Device device : devices) {
            // isInstance checks the device's real class, e.g. "is this device a Gadget?"
            if (halimaw.getTarget().isInstance(device)) {
                options.add(device);
            }
        }
        return options.get(random.nextInt(options.size()));
    }

    /**
     * Tries a fix on a damaged device. Only the halimaw's correct fix works:
     * it repairs the device and gives points back. A wrong fix changes nothing and returns false.
     */
    public boolean fix(Device device, Halimaw halimaw, Fix fix) {
        if (fix != halimaw.getFix()) {
            return false;
        }
        device.repair(DAMAGE);
        score = Math.min(100, score + FIX_BONUS); // the score never goes above 100
        return true;
    }

    /** A solved message makes us ready for one halimaw tonight (null = not ready for any). */
    public void setReady(Halimaw halimaw) {
        ready = halimaw;
    }

    /** True if the laptop (with the final project) has been destroyed. This loses the game. */
    public boolean isLaptopLost() {
        for (Device device : devices) {
            if (device instanceof Laptop && device.getIntegrity() == 0) {
                return true;
            }
        }
        return false;
    }

    /** A COPY of the device list, so other classes can look at it but cannot add or remove devices. */
    public List<Device> getDevices() {
        return new ArrayList<>(devices);
    }

    public int getMoney() {
        return money;
    }

    public int getScore() {
        return score;
    }
}
