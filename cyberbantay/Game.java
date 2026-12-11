package cyberbantay;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * GAME - runs one whole game of 5 nights (Monday to Friday).
 *
 * Every night:
 *   1. startNight(): the allowance is added, tonight's attacks are planned,
 *      and sometimes a coded message appears.
 *   2. The attacks happen hour by hour, from 12 AM (hour 0) to 4 AM (hour 4): attack().
 *   3. endNight(): 5 AM, the night is survived. After night 5, the player wins.
 * The game is lost right away if the laptop is destroyed or the score reaches 0.
 *
 * Easy and Hard: Hard gives less money (PHP 700 instead of 1,000) and one more attack every night.
 *
 * The game uses ONE Random object made from a seed. The same seed always gives the same
 * attacks, which is how the tests and the demo are repeatable.
 * It implements Serializable so the whole game can be saved to a file and loaded later.
 */
public class Game implements Serializable {

    public static final int NIGHTS = 5;
    public static final int HOURS = 5;                // 12 AM, 1 AM, 2 AM, 3 AM, 4 AM
    public static final int EASY_ALLOWANCE = 1_000;
    public static final int HARD_ALLOWANCE = 700;
    public static final double MESSAGE_CHANCE = 0.6;  // 60% of nights have a coded message

    private final long seed;
    private final boolean hard;
    private final Random random;
    private final Dorm dorm;
    // schedule.get(hour) = the list of halimaw that attack at that hour (it can be empty)
    private List<List<Halimaw>> schedule = new ArrayList<>();
    private InterceptedMessage message;   // tonight's coded message, or null
    private int night = 1;
    private boolean nightStarted;         // true between startNight() and endNight()
    private boolean over;
    private boolean won;
    private String endReason = "";

    public Game(long seed, boolean hard) {
        this.seed = seed;
        this.hard = hard;
        random = new Random(seed);
        dorm = new Dorm(random); // the dorm uses the same Random, so everything follows the seed
    }

    /** 3 attacks on night 1, one more each night (7 on night 5). Hard adds one more every night. */
    public int attacksForNight(int n) {
        return n + 2 + (hard ? 1 : 0);
    }

    /** Money the player gets every evening. */
    public int allowance() {
        return hard ? HARD_ALLOWANCE : EASY_ALLOWANCE;
    }

    /** Evening: allowance, tonight's attacks, and maybe a coded message. */
    public void startNight() {
        if (nightStarted || over) {
            return; // a loaded game continues the evening it was saved in, without paying twice
        }
        nightStarted = true;
        dorm.addMoney(allowance());
        dorm.setReady(null); // last night's warning no longer counts

        // Make 5 empty hours, then drop each of tonight's attacks into a random hour.
        schedule = new ArrayList<>();
        for (int h = 0; h < HOURS; h++) {
            schedule.add(new ArrayList<>());
        }
        Halimaw[] all = Halimaw.values();
        for (int i = 0; i < attacksForNight(night); i++) {
            schedule.get(random.nextInt(HOURS)).add(all[random.nextInt(all.length)]);
        }

        // 60% of the time, a coded message about tonight's main halimaw appears.
        message = random.nextDouble() < MESSAGE_CHANCE ? InterceptedMessage.create(mainHalimaw(), random) : null;
    }

    /** The halimaw that attacks the most times tonight. The coded message is about this one. */
    public Halimaw mainHalimaw() {
        List<Halimaw> all = getAttacks();
        Halimaw main = all.get(0);
        for (Halimaw h : all) {
            if (count(all, h) > count(all, main)) {
                main = h;
            }
        }
        return main;
    }

    /** How many times a halimaw appears in a list. */
    private static int count(List<Halimaw> list, Halimaw h) {
        int n = 0;
        for (Halimaw x : list) {
            n += x == h ? 1 : 0;
        }
        return n;
    }

    /** If the message was solved, the player is ready: the main halimaw is half as likely to get in. */
    public void useMessage() {
        if (message != null && message.isSolved()) {
            dorm.setReady(mainHalimaw());
        }
    }

    /**
     * One attack. The Dorm decides if it gets in; then we check if the game is lost.
     * Returns the damaged device, or null if it was blocked.
     */
    public Device attack(Halimaw halimaw) {
        Device hit = dorm.attack(halimaw);
        if (dorm.isLaptopLost()) {
            end(false, "Your laptop and your final project were destroyed.");
        } else if (dorm.getScore() == 0) {
            end(false, "Your security score fell to 0.");
        }
        return hit;
    }

    /** 5 AM: the night is survived. Surviving night 5 wins the game. */
    public void endNight() {
        nightStarted = false;
        night++;
        if (night > NIGHTS && !over) {
            end(true, "You survived all five nights and submitted your final project.");
        }
    }

    /** Ends the game as a win or a loss, with the reason shown to the player. */
    private void end(boolean win, String reason) {
        over = true;
        won = win;
        endReason = reason;
    }

    /** Turns an hour number into a clock time: 0 -> "12:00 AM", 1 -> "1:00 AM", and so on. */
    public static String clock(int hour) {
        return (hour == 0 ? 12 : hour) + ":00 AM";
    }

    // ----- save and load -----
    // Serialization turns the whole Game object (with its Dorm, devices and message) into bytes
    // in a file, and back. That is why these classes implement Serializable.

    /** Saves the whole game to a file. try-with-resources closes the file even if something fails. */
    public void save(String file) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(this);
        }
    }

    /** Loads a saved game. Any problem with the file becomes an IOException with a clear message. */
    public static Game load(String file) throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (Game) in.readObject();
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException(file + " is not a CyberBantay save file");
        }
    }

    // ----- getters -----

    /** Tonight's attacks at one hour (0 = 12 AM ... 4 = 4 AM). Returns a copy so nobody can change the plan. */
    public List<Halimaw> attacksAt(int hour) {
        return new ArrayList<>(schedule.get(hour));
    }

    /** All of tonight's attacks, from 12 AM to 4 AM. */
    public List<Halimaw> getAttacks() {
        List<Halimaw> all = new ArrayList<>();
        for (List<Halimaw> hour : schedule) {
            all.addAll(hour);
        }
        return all;
    }

    public Dorm getDorm() {
        return dorm;
    }

    public InterceptedMessage getMessage() {
        return message;
    }

    /** The current night, 1 to 5 (6 after the last night is survived). */
    public int getNight() {
        return night;
    }

    public long getSeed() {
        return seed;
    }

    public boolean isHard() {
        return hard;
    }

    public boolean isOver() {
        return over;
    }

    public boolean isWon() {
        return won;
    }

    public String getEndReason() {
        return endReason;
    }
}
