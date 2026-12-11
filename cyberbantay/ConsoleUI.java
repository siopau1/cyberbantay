package cyberbantay;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.Scanner;

/**
 * CONSOLE UI - everything the player SEES and TYPES: menus, story text, the night clock,
 * and the questions after a halimaw gets in.
 *
 * The rules of the game are NOT here; they live in Game and Dorm. This class only asks
 * the player what to do, calls Game and Dorm, and prints the result.
 * Keeping input/output in one class is why we could add GameWindow without changing any game class:
 * ConsoleUI works with any InputStream and PrintStream (keyboard and terminal, the window,
 * or the text used by the tests).
 */
public class ConsoleUI {

    private static final String LINE = "------------------------------------------------------------";
    static final String SAVE_FILE = "cyberbantay.sav"; // also used by GameWindow

    /** The story shown at the start of a new game. */
    static final String INTRO = // also used by GameWindow
            "You are a freshman BS Computer Science student at UP Visayas in Miagao.\n"
            + "Your CMSC 22 final project is due Friday, and it lives on your laptop.\n"
            + "But this week, halimaw have been haunting the dorm Wi-Fi.\n"
            + "Every night from 12 AM to 5 AM, they attack your devices.\n"
            + "At 5 AM they go back to the dark. Survive five nights.";

    /** One short story line for each night: index 0 = night 1 (Monday) ... index 4 = night 5 (Friday). */
    static final String[] NIGHT_STORY = { // also used by GameWindow
        "MONDAY. Your phone keeps buzzing with \"free load\" links from numbers you don't know.",
        "TUESDAY. Your roommate says his PC turned on by itself at 2 AM.",
        "WEDNESDAY. A brownout hits Miagao. When the power comes back, the router lights blink strangely.",
        "THURSDAY. The whole dorm is cramming. More devices online means more doors for the halimaw.",
        "FRIDAY. Your final project is due at 8 AM. Hold on until 5 AM.",
    };

    /** Typing this at ANY question leaves: during a game, back to the main menu; in the main menu, closes the game. */
    private static final String QUIT_KEY = "q";

    private final Scanner in;      // reads what the player types
    private final PrintStream out; // where the game's text goes
    private boolean inGame;        // true while a game is being played

    /**
     * Thrown when the player types q and confirms. It jumps straight out of whatever question
     * the player was on (a menu, a key, a fix) back to play() or run(), which catch it.
     */
    private static class QuitRequest extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    /** input/output can be the keyboard and terminal, the game window, or test text. */
    public ConsoleUI(InputStream input, PrintStream output) {
        in = new Scanner(input);
        out = output;
    }

    // ----- input helpers -----

    /**
     * Shows a question and returns what the player typed (without extra spaces).
     * Every question in the game goes through here, so this is where q (quit) is checked.
     */
    public String ask(String prompt) {
        while (true) {
            out.print(prompt);
            String text = in.nextLine().trim();
            if (!text.equalsIgnoreCase(QUIT_KEY)) {
                return text;
            }
            if (confirmQuit()) {
                throw new QuitRequest();
            }
            // the player changed their mind: ask the same question again
        }
    }

    /** Asks "are you sure?" so q is never pressed by accident. */
    private boolean confirmQuit() {
        out.print(inGame ? "Quit this game and go back to the main menu? Unsaved progress is lost. (y/n) > "
                : "Close CyberBantay? (y/n) > ");
        return in.nextLine().trim().equalsIgnoreCase("y");
    }

    /**
     * Keeps asking until the player types a whole number from min to max.
     * Letters, empty input or numbers out of range never crash the game; they just ask again.
     */
    public int askNumber(String prompt, int min, int max) {
        while (true) {
            try {
                int value = Integer.parseInt(ask(prompt));
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // not a number: falls through to the message below
            }
            out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    /** Prints a heading between two lines. */
    private void title(String text) {
        out.println("\n" + LINE + "\n" + text + "\n" + LINE);
    }

    // ----- main menu -----

    /** Shows the main menu again and again until the player chooses 0) Quit (or types q). */
    public void run() {
        out.println("=== CYBERBANTAY: Survive the Night ===");
        try {
            while (true) {
                out.println("\n1) New game  2) Load game  3) Cipher Toolkit  4) Halimaw Guide  5) How to play  0) Quit");
                int choice = askNumber("> ", 0, 5);
                if (choice == 0) {
                    break;
                }
                mainMenu(choice);
            }
        } catch (QuitRequest e) {
            // q in the main menu (or in its toolkit or guide): close the game
        }
        out.println("Sleep well. Ingat!");
    }

    /** Does what the player picked in the main menu. */
    private void mainMenu(int choice) {
        if (choice == 1) {
            newGame();
        } else if (choice == 2) {
            load();
        } else if (choice == 3) {
            toolkit();
        } else if (choice == 4) {
            guide();
        } else {
            howToPlay();
        }
    }

    /** Asks for Easy or Hard and a seed, shows the story intro, then plays. */
    private void newGame() {
        boolean hard = askNumber("Difficulty: 1) Easy  2) Hard > ", 1, 2) == 2;
        long seed = toSeed(ask("Seed (press Enter for random) > "));
        title("CYBERBANTAY");
        out.println(INTRO);
        play(new Game(seed, hard));
    }

    /**
     * Turns what the player typed into a seed. Enter = a random seed from the clock;
     * a number = that number; any other text = a number made from the text (so "UPV" works too).
     */
    private long toSeed(String text) {
        if (text.isEmpty()) {
            return System.nanoTime() % 1_000_000;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return text.hashCode();
        }
    }

    /** Loads cyberbantay.sav and continues that game. */
    private void load() {
        try {
            play(Game.load(SAVE_FILE));
        } catch (IOException e) {
            out.println("Load failed: " + e.getMessage());
        }
    }

    /** The rules in a few lines. */
    private void howToPlay() {
        title("HOW TO PLAY");
        out.println("Every evening you get an allowance. Buy defenses: each one weakens one halimaw.");
        out.println("From 12 AM to 4 AM the halimaw attack. Each gets through 60% of the time,");
        out.println("or 20% if you own its defense. Decrypting a strange message halves the chance");
        out.println("of tonight's main halimaw.");
        out.println("If one gets through: -12 points and the device is damaged. Pick the right fix");
        out.println("right away to repair it and get 6 points back.");
        out.println("Win: survive all " + Game.NIGHTS + " nights. Lose: your laptop is destroyed or your score hits 0.");
        out.println("Easy: PHP 1,000 every night. Hard: PHP 700 and one more attack every night.");
        out.println("Type q at any time to quit the game and go back to the main menu.");
    }

    /** HALIMAW GUIDE: describes every halimaw, the real attack behind it, its defense and its fix. */
    private void guide() {
        title("HALIMAW GUIDE");
        for (Halimaw h : Halimaw.values()) {
            out.printf("%n%s (%s) - attacks the %s%n", h.getName().toUpperCase(), h.getAttack(),
                    h.getTarget().getSimpleName());
            out.println("  " + h.getDescription());
            out.printf("  Defense: %s (PHP %,d). %s%n", h.getDefense(), h.getPrice(), h.getDefenseInfo());
            out.println("  Fix: " + h.getFix().getLabel());
        }
    }

    // ----- one game -----

    /** Plays nights until the game is over, then shows YOU WIN! or GAME OVER. Typing q leaves early. */
    public void play(Game game) {
        out.printf("%s mode, seed %d. Your allowance is PHP %,d every night.%n",
                game.isHard() ? "Hard" : "Easy", game.getSeed(), game.allowance());
        out.println("Tip: type q at any time to quit to the main menu.");
        inGame = true;
        try {
            while (!game.isOver()) {
                playNight(game);
            }
            title(game.isWon() ? "YOU WIN!" : "GAME OVER");
            out.println(game.getEndReason() + " Final score: " + game.getDorm().getScore() + "/100");
        } catch (QuitRequest e) {
            out.println("You left the game. Back to the main menu.");
        } finally {
            inGame = false; // runs whether the game ended normally or the player quit
        }
    }

    /** One night: evening -> message -> 12 AM to 4 AM -> 5 AM. */
    private void playNight(Game game) {
        game.startNight();
        evening(game);
        decrypt(game);
        for (int hour = 0; hour < Game.HOURS && !game.isOver(); hour++) {
            hour(game, hour);
        }
        if (!game.isOver()) {
            title("5:00 AM   The halimaw go back to the dark. You survived night " + game.getNight() + ".");
            out.println("Score: " + game.getDorm().getScore() + "/100");
            game.endNight();
        }
    }

    // ----- evening -----

    /** The evening before the night: shows the money and story, then the evening menu until 0) Start the night. */
    private void evening(Game game) {
        Dorm dorm = game.getDorm();
        title(String.format("NIGHT %d/%d   Money: PHP %,d   Score: %d   Halimaw tonight: %d",
                game.getNight(), Game.NIGHTS, dorm.getMoney(), dorm.getScore(), game.getAttacks().size()));
        out.println(NIGHT_STORY[game.getNight() - 1]);
        while (true) {
            out.println("\n1) Buy a defense  2) View dorm  3) Halimaw Guide  4) Cipher Toolkit  5) Save  0) Start the night  q) Quit");
            int choice = askNumber("> ", 0, 5);
            if (choice == 0) {
                return;
            }
            eveningMenu(game, choice);
        }
    }

    /** Does what the player picked in the evening menu. */
    private void eveningMenu(Game game, int choice) {
        if (choice == 1) {
            buy(game.getDorm());
        } else if (choice == 2) {
            showDorm(game.getDorm());
        } else if (choice == 3) {
            guide();
        } else if (choice == 4) {
            toolkit();
        } else {
            save(game);
        }
    }

    /** Lists the six defenses with prices; the Dorm checks the money and buys the chosen one. */
    private void buy(Dorm dorm) {
        Halimaw[] all = Halimaw.values();
        for (int i = 0; i < all.length; i++) {
            String owned = dorm.hasDefense(all[i]) ? "  [owned]" : "";
            out.printf("  %d) %-9s PHP %,5d  against %s%s%n", i + 1, all[i].getDefense(), all[i].getPrice(),
                    all[i].getName(), owned);
        }
        int choice = askNumber("Buy (0 = back, q = quit) > ", 0, all.length);
        if (choice > 0) {
            boolean bought = dorm.buyDefense(all[choice - 1]);
            out.printf(bought ? "Bought. Money left: PHP %,d%n" : "You can't buy that (owned or not enough money: PHP %,d).%n",
                    dorm.getMoney());
        }
    }

    /** Shows every device's integrity and status, and the chance of each halimaw getting in. */
    private void showDorm(Dorm dorm) {
        for (Device device : dorm.getDevices()) {
            out.printf("  %-13s %3d  %s%n", device.getName(), device.getIntegrity(), device.getStatus());
        }
        out.println("Chance each halimaw gets through:");
        for (Halimaw h : Halimaw.values()) {
            out.printf("  %-15s %3.0f%%%n", h.getName(), dorm.chance(h) * 100);
        }
    }

    /** Saves the game to cyberbantay.sav. */
    private void save(Game game) {
        try {
            game.save(SAVE_FILE);
            out.println("Saved to " + SAVE_FILE);
        } catch (IOException e) {
            out.println("Save failed: " + e.getMessage());
        }
    }

    // ----- strange message -----

    /** If there is a coded message tonight, lets the player try to decrypt it (or skip). */
    private void decrypt(Game game) {
        InterceptedMessage message = game.getMessage();
        if (message == null || message.isSolved()) {
            return;
        }
        title("A STRANGE MESSAGE APPEARED IN THE DORM GROUP CHAT");
        out.println(message.getCiphertext() + "\nHint: " + message.getHint());
        while (!message.isSolved()) {
            int choice = askNumber("1) Try a cipher and key  2) Frequency analysis  0) Skip  q) Quit > ", 0, 2);
            if (choice == 0) {
                return;
            }
            decryptTry(message, choice);
        }
        game.useMessage();
        out.println("DECRYPTED: " + message.getPlaintext());
        out.println("You are ready: " + game.mainHalimaw().getName() + " is half as likely to get through tonight.");
    }

    /** One try: frequency analysis (choice 2), or a cipher and key (choice 1). A bad key shows an error instead of crashing. */
    private void decryptTry(InterceptedMessage message, int choice) {
        if (choice == 2) {
            out.println("Most likely Caesar key: " + CaesarCipher.crack(message.getCiphertext()));
            return;
        }
        String cipher = chooseCipher();
        try {
            String result = message.tryDecrypt(cipher, ask("Key > "));
            if (!message.isSolved()) {
                out.println("Result: " + result + "\nThat is not readable. Try again.");
            }
        } catch (IllegalArgumentException e) {
            out.println("Error: " + e.getMessage());
        }
    }

    // ----- the night, hour by hour -----

    /** One hour of the night: every halimaw scheduled for this hour attacks, one at a time. */
    private void hour(Game game, int hour) {
        title(Game.clock(hour) + "   Score: " + game.getDorm().getScore());
        if (game.attacksAt(hour).isEmpty()) {
            out.println("  All quiet...");
        }
        for (Halimaw halimaw : game.attacksAt(hour)) {
            Device hit = game.attack(halimaw); // null means it was blocked
            if (hit == null) {
                out.printf("  [BLOCKED] %-15s%n", halimaw.getName());
            } else {
                out.printf("  [GOT IN ] %-15s -> %s (%s), integrity %d%n", halimaw.getName(), hit.getName(),
                        hit.getStatus(), hit.getIntegrity());
                if (game.isOver()) {
                    return; // the laptop was destroyed or the score hit 0
                }
                chooseFix(game.getDorm(), hit, halimaw);
            }
        }
    }

    /** A halimaw got in: the player must pick one of the five fixes right away. */
    private void chooseFix(Dorm dorm, Device device, Halimaw halimaw) {
        out.printf("%n%s (%s) got into the %s! How do you fix it?%n", halimaw.getName(), halimaw.getAttack(),
                device.getName());
        Fix[] all = Fix.values();
        for (int i = 0; i < all.length; i++) {
            out.println("  " + (i + 1) + ") " + all[i].getLabel());
        }
        Fix pick = all[askNumber("Fix (q = quit) > ", 1, all.length) - 1];
        if (dorm.fix(device, halimaw, pick)) {
            out.println("  Fixed! +" + Dorm.FIX_BONUS + " points.");
        } else {
            out.println("  That did not work. The right fix was: " + halimaw.getFix().getLabel() + ".");
        }
    }

    // ----- cipher toolkit -----

    /** CIPHER TOOLKIT: encrypt, decrypt or crack text, until the player chooses 0) Back. */
    private void toolkit() {
        while (true) {
            int choice = askNumber("\nTOOLKIT: 1) Encrypt  2) Decrypt  3) Crack Caesar  0) Back > ", 0, 3);
            if (choice == 0) {
                return;
            }
            try {
                toolkitAction(choice);
            } catch (IllegalArgumentException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    /**
     * Does one toolkit action. Note: the cipher comes from CipherFactory (Factory pattern) and is used
     * only through the CipherStrategy interface (Strategy pattern), so this code works for every cipher.
     */
    private void toolkitAction(int choice) {
        if (choice == 3) {
            out.println("Most likely key: " + CaesarCipher.crack(ask("Ciphertext > ")));
            return;
        }
        CipherStrategy cipher = CipherFactory.create(chooseCipher());
        String text = ask("Text > ");
        String key = ask("Key (" + cipher.getKeyHint() + ") > ");
        out.println("Result: " + (choice == 1 ? cipher.encrypt(text, key) : cipher.decrypt(text, key)));
    }

    /** Shows the cipher names and returns the one the player picks. */
    private String chooseCipher() {
        String[] names = CipherFactory.NAMES;
        for (int i = 0; i < names.length; i++) {
            out.println("  " + (i + 1) + ") " + names[i]);
        }
        return names[askNumber("Cipher > ", 1, names.length) - 1];
    }
}
