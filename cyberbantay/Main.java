package cyberbantay;

import java.awt.GraphicsEnvironment;

/**
 * MAIN - the starting point of CyberBantay: Survive the Night.
 *
 * Java always starts a program at main(). This class only decides WHERE the game is shown:
 *   - normally, in its own window (GameWindow);
 *   - in the terminal, if the player runs it with the argument --console,
 *     or if the computer has no screen (for example, a server).
 */
public class Main {

    public static void main(String[] args) {
        // Did the player ask for the terminal version? (java -jar CyberBantay.jar --console)
        boolean console = args.length > 0 && args[0].equals("--console");

        // A computer with a screen opens the game window, then main() is done.
        // The window keeps the program running until it is closed.
        if (!console && !GraphicsEnvironment.isHeadless()) {
            GameWindow.open();
            return;
        }

        // Terminal version: ConsoleUI reads from the keyboard and prints to the screen.
        try {
            new ConsoleUI(System.in, System.out).run();
        } catch (java.util.NoSuchElementException e) {
            // Happens if the input is closed (for example, Ctrl+D), so we exit politely.
            System.out.println("\nInput closed. Goodbye.");
        }
    }
}
