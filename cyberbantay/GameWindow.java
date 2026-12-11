package cyberbantay;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;

/**
 * GAME WINDOW - the graphical version of the game, with buttons, in a dark "night shift" style.
 *
 * Screens (shown one at a time with a CardLayout):
 *   TITLE   - New game (Easy / Hard), Load, Halimaw Guide, How to Play, Quit
 *   STORY   - "NIGHT 1 - MONDAY" and that night's story, on a black screen
 *   EVENING - buy defenses with buttons, see the devices, then start the night
 *   NIGHT   - the clock runs from 12 AM to 5 AM by itself; the seven devices are shown like
 *             security monitors; when a halimaw gets in, red eyes appear with five fix buttons
 *   RESULT  - "5:00 AM - you survived", "YOU WIN!" or "GAME OVER"
 *
 * HALIMAW GUIDE - a book with a card and a page for each halimaw: what it does, how to beat it,
 *   and (in a game) whether you own its defense. In a game it opens anytime: the button on every
 *   screen, the coded-message window, or the G key. The night clock pauses while it is open.
 *
 * The rules are NOT here: this class only calls Game and Dorm (the same classes the console uses)
 * and shows the result. "Exit to Menu" is on every game screen, so the player can leave anytime.
 *
 * Swing rule: the window may only change on Swing's own thread. The night clock uses
 * javax.swing.Timer, which runs its code on that thread, so no extra threads are needed.
 */
public class GameWindow {

    // ----- look -----
    private static final Color BLACK = new Color(8, 9, 12);
    private static final Color PANEL = new Color(20, 23, 30);
    private static final Color TEXT = new Color(215, 222, 232);
    private static final Color DIM = new Color(120, 128, 140);
    private static final Color RED = new Color(220, 45, 45);
    private static final Color GREEN = new Color(70, 200, 110);
    private static final Color AMBER = new Color(235, 170, 60);
    private static final String FONT = Font.MONOSPACED;

    /** Milliseconds between steps of the night: each attack, and each new hour. */
    private static final int STEP_DELAY = 1100;

    // ----- screens -----
    private final JFrame frame = new JFrame("CyberBantay: Survive the Night");
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final JTextField seedField = new JTextField(8);

    private final JLabel storyTitle = label("", 40, RED);
    private final JTextArea storyText = textArea(18);

    private final JLabel eveningInfo = label("", 18, TEXT);
    private final JPanel shop = new JPanel(new GridLayout(0, 2, 10, 10));
    private final JPanel eveningDevices = new JPanel(new GridLayout(0, 1, 0, 6));

    private final JLabel nightLabel = label("", 26, TEXT);
    private final JLabel scoreLabel = label("", 20, TEXT);
    private final JLabel clockLabel = label("", 46, TEXT);
    private final JPanel monitors = new JPanel(new GridLayout(0, 4, 10, 10));
    private final JLabel logLabel = label(" ", 18, TEXT);
    private final JPanel bottom = new JPanel(new CardLayout());
    private final JLabel alertLabel = label("", 20, Color.WHITE);
    private final JPanel fixButtons = new JPanel(new GridLayout(1, 0, 8, 0));
    private final Portrait alertPortrait = new Portrait(190, 130, false); // shows the halimaw that got in
    private Halimaw alertHalimaw;                                  // the halimaw in the alert right now
    private String current = "title";                              // the screen shown right now

    private final JLabel resultTitle = label("", 44, RED);
    private final JTextArea resultText = textArea(18);
    private final JButton resultButton = button("Continue", RED);

    // ----- game state -----
    private Game game;
    private final List<DeviceMonitor> deviceMonitors = new ArrayList<>();
    private List<Halimaw> hourAttacks = new ArrayList<>();
    private int hour;
    private int attackIndex;
    private Timer timer; // the next step of the night, so "Exit to Menu" can stop it

    /** Opens the window on Swing's thread. */
    public static void open() {
        SwingUtilities.invokeLater(() -> new GameWindow().start());
    }

    private void start() {
        screens.add(titleScreen(), "title");
        screens.add(storyScreen(), "story");
        screens.add(eveningScreen(), "evening");
        screens.add(nightScreen(), "night");
        screens.add(resultScreen(), "result");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(screens);
        // Shortcut: press G during a game (story, evening or night) to open the Halimaw Guide.
        JRootPane root = frame.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke('G', 0), "guide");
        root.getActionMap().put("guide", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (current.equals("story") || current.equals("evening") || current.equals("night")) {
                    guideInGame();
                }
            }
        });
        frame.setSize(1100, 720);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void show(String screen) {
        current = screen;
        cards.show(screens, screen);
    }

    /**
     * Opens the Halimaw Guide from inside a game. If a halimaw just got in,
     * the guide opens on its page; otherwise on the first page.
     */
    private void guideInGame() {
        openGuide(alertHalimaw != null ? alertHalimaw : Halimaw.values()[0], true);
    }

    // =====================================================================
    // small helpers to make dark labels, buttons and panels
    // =====================================================================

    private static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT, Font.BOLD, size));
        label.setForeground(color);
        return label;
    }

    private static JTextArea textArea(int size) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(TEXT);
        area.setFont(new Font(FONT, Font.PLAIN, size));
        return area;
    }

    private static JButton button(String text, Color color) {
        JButton b = new JButton(text);
        b.setFont(new Font(FONT, Font.BOLD, 16));
        b.setForeground(Color.WHITE);
        b.setBackground(color.darker());
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(color, 2),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        return b;
    }

    private static JPanel dark(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(BLACK);
        return panel;
    }

    private static JPanel row(JComponent... items) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
        row.setOpaque(false);
        for (JComponent item : items) {
            row.add(item);
        }
        return row;
    }

    /** Wraps a component in a scroll pane for the info dialogs. */
    private static JScrollPane scroll(JComponent c, int width, int height) {
        JScrollPane pane = new JScrollPane(c);
        pane.setPreferredSize(new Dimension(width, height));
        return pane;
    }

    // =====================================================================
    // TITLE screen
    // =====================================================================

    private JPanel titleScreen() {
        JPanel panel = dark(new GridBagLayout());
        Box box = Box.createVerticalBox();
        JLabel title = label("CYBERBANTAY", 64, RED);
        JLabel subtitle = label("Survive the Night", 26, TEXT);
        JButton easy = button("New Game - Easy", GREEN);
        JButton hard = button("New Game - Hard", RED);
        JButton load = button("Load Game", DIM);
        JButton guide = button("Halimaw Guide", DIM);
        JButton help = button("How to Play", DIM);
        JButton quit = button("Quit", DIM);
        easy.addActionListener(e -> newGame(false));
        hard.addActionListener(e -> newGame(true));
        load.addActionListener(e -> loadGame());
        guide.addActionListener(e -> openGuide(Halimaw.values()[0], false));
        help.addActionListener(e -> openHelp());
        quit.addActionListener(e -> System.exit(0));
        JLabel seedLabel = label("Seed (optional):", 14, DIM);
        for (JComponent c : new JComponent[] {title, subtitle}) {
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
            box.add(c);
        }
        box.add(Box.createVerticalStrut(30));
        box.add(row(easy, hard));
        box.add(row(load, guide, help, quit));
        box.add(row(seedLabel, seedField));
        panel.add(box);
        return panel;
    }

    /** Starts a new game. An empty seed means a random game; a typed seed replays the same game. */
    private void newGame(boolean hard) {
        String text = seedField.getText().trim();
        long seed;
        try {
            seed = text.isEmpty() ? System.nanoTime() % 1_000_000 : Long.parseLong(text);
        } catch (NumberFormatException e) {
            seed = text.hashCode();
        }
        game = new Game(seed, hard);
        buildMonitors();
        info("CyberBantay", ConsoleUI.INTRO, 640, 150);
        showStory();
    }

    private void loadGame() {
        try {
            game = Game.load(ConsoleUI.SAVE_FILE);
            buildMonitors();
            showStory();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Load failed: " + e.getMessage());
        }
    }

    // =====================================================================
    // STORY screen: "NIGHT 1 - MONDAY"
    // =====================================================================

    private JPanel storyScreen() {
        JPanel panel = dark(new BorderLayout(0, 20));
        panel.setBorder(BorderFactory.createEmptyBorder(120, 140, 80, 140));
        storyTitle.setHorizontalAlignment(SwingConstants.CENTER);
        JButton next = button("Continue", RED);
        JButton guide = button("Halimaw Guide (G)", DIM);
        next.addActionListener(e -> showEvening());
        guide.addActionListener(e -> guideInGame());
        panel.add(storyTitle, BorderLayout.NORTH);
        panel.add(storyText, BorderLayout.CENTER);
        panel.add(row(guide, next), BorderLayout.SOUTH);
        return panel;
    }

    private void showStory() {
        game.startNight(); // allowance and tonight's attacks (does nothing twice for a loaded game)
        int night = game.getNight();
        String[] parts = ConsoleUI.NIGHT_STORY[night - 1].split("\\. ", 2);
        storyTitle.setText("NIGHT " + night + "  -  " + parts[0]);
        storyText.setText("\n" + parts[1] + "\n\nHalimaw tonight: " + game.getAttacks().size()
                + "\nSurvive from 12 AM until 5 AM.");
        show("story");
    }

    // =====================================================================
    // EVENING screen: buy defenses
    // =====================================================================

    private JPanel eveningScreen() {
        JPanel panel = dark(new BorderLayout(16, 16));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        shop.setOpaque(false);
        eveningDevices.setOpaque(false);
        JPanel center = new JPanel(new GridLayout(1, 2, 20, 0));
        center.setOpaque(false);
        center.add(titled("DEFENSES (one for each halimaw)", shop));
        center.add(titled("YOUR DORM", eveningDevices));
        JButton guide = button("Halimaw Guide (G)", DIM);
        JButton toolkit = button("Cipher Toolkit", DIM);
        JButton save = button("Save", DIM);
        JButton exit = button("Exit to Menu", DIM);
        JButton go = button("START THE NIGHT", RED);
        guide.addActionListener(e -> guideInGame());
        toolkit.addActionListener(e -> toolkit());
        save.addActionListener(e -> save());
        exit.addActionListener(e -> exitToMenu());
        go.addActionListener(e -> startNight());
        panel.add(eveningInfo, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        panel.add(row(guide, toolkit, save, exit, go), BorderLayout.SOUTH);
        return panel;
    }

    private static JPanel titled(String title, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(label(title, 16, DIM), BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void showEvening() {
        Dorm dorm = game.getDorm();
        eveningInfo.setText(String.format("NIGHT %d/%d - EVENING     Money: PHP %,d     Score: %d/100",
                game.getNight(), Game.NIGHTS, dorm.getMoney(), dorm.getScore()));
        shop.removeAll();
        for (Halimaw h : Halimaw.values()) {
            shop.add(defenseButton(dorm, h));
        }
        eveningDevices.removeAll();
        for (Device d : dorm.getDevices()) {
            JLabel line = label(String.format("%-13s %3d  %s", d.getName(), d.getIntegrity(), d.getStatus()), 15,
                    d.getIntegrity() == 100 ? GREEN : AMBER);
            eveningDevices.add(line);
        }
        shop.revalidate();
        eveningDevices.revalidate();
        show("evening");
    }

    /** One shop button: the defense, its price and the halimaw it weakens. Grey if owned or too expensive. */
    private JButton defenseButton(Dorm dorm, Halimaw h) {
        boolean owned = dorm.hasDefense(h);
        boolean affordable = dorm.getMoney() >= h.getPrice();
        String price = owned ? "OWNED" : String.format("PHP %,d", h.getPrice()) + (affordable ? "" : " - not enough money");
        JButton b = button(String.format("<html><center><font size=5>%s</font><br>%s<br>weakens %s</center></html>",
                h.getDefense(), price, h.getName()), owned || !affordable ? DIM : GREEN);
        b.setToolTipText(h.getDefenseInfo());
        b.setEnabled(!owned && affordable);
        b.addActionListener(e -> {
            if (!dorm.buyDefense(h)) {
                JOptionPane.showMessageDialog(frame, "Not enough money for " + h.getDefense() + ".");
            }
            showEvening();
        });
        return b;
    }

    private void save() {
        try {
            game.save(ConsoleUI.SAVE_FILE);
            JOptionPane.showMessageDialog(frame, "Saved to " + ConsoleUI.SAVE_FILE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Save failed: " + e.getMessage());
        }
    }

    // =====================================================================
    // STRANGE MESSAGE dialog (before the night)
    // =====================================================================

    private void startNight() {
        InterceptedMessage message = game.getMessage();
        if (message != null && !message.isSolved()) {
            messageDialog(message);
        }
        beginNight();
    }

    /** Shows the coded message with a cipher box, a key box and three buttons. */
    private void messageDialog(InterceptedMessage message) {
        JDialog dialog = new JDialog(frame, "A strange message appeared in the dorm group chat", true);
        JTextArea text = new JTextArea(message.getCiphertext() + "\n\nHint: " + message.getHint(), 7, 52);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setFont(new Font(FONT, Font.PLAIN, 15));
        JComboBox<String> cipher = new JComboBox<>(CipherFactory.NAMES);
        JTextField key = new JTextField(12);
        JLabel result = new JLabel(" ");
        JButton tryIt = new JButton("Decrypt");
        JButton freq = new JButton("Frequency analysis");
        JButton skip = new JButton("Skip");
        tryIt.addActionListener(e -> tryMessage(dialog, message, (String) cipher.getSelectedItem(), key.getText(), result));
        freq.addActionListener(e -> result.setText("Most likely Caesar key: " + CaesarCipher.crack(message.getCiphertext())));
        JButton guide = new JButton("Halimaw Guide");
        skip.addActionListener(e -> dialog.dispose());
        guide.addActionListener(e -> guideInGame()); // check which halimaw the message is about
        JPanel controls = new JPanel(new GridLayout(2, 1));
        controls.add(row(new JLabel("Cipher:"), cipher, new JLabel("Key:"), key));
        controls.add(row(tryIt, freq, skip, guide));
        result.setFont(new Font(FONT, Font.BOLD, 14));
        result.setBorder(BorderFactory.createEmptyBorder(6, 10, 8, 10));
        dialog.add(new JScrollPane(text), BorderLayout.NORTH);
        dialog.add(controls, BorderLayout.CENTER);
        dialog.add(result, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true); // waits here until the dialog closes
    }

    private void tryMessage(JDialog dialog, InterceptedMessage message, String cipher, String key, JLabel result) {
        try {
            message.tryDecrypt(cipher, key);
        } catch (IllegalArgumentException e) {
            result.setText("Error: " + e.getMessage());
            return;
        }
        if (!message.isSolved()) {
            result.setText("That is not readable. Try again.");
            return;
        }
        game.useMessage();
        dialog.dispose();
        info("Decrypted!", message.getPlaintext() + "\n\nYou are ready: " + game.mainHalimaw().getName()
                + " is half as likely to get in tonight.", 560, 170);
    }

    // =====================================================================
    // NIGHT screen: the clock runs by itself
    // =====================================================================

    private JPanel nightScreen() {
        JPanel panel = dark(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        // The guide button stays on top the whole night; the clock pauses while the guide is open.
        JButton guide = button("Halimaw Guide (G)", AMBER);
        guide.addActionListener(e -> guideInGame());
        top.add(nightLabel, BorderLayout.WEST);
        top.add(row(scoreLabel, guide), BorderLayout.CENTER);
        top.add(clockLabel, BorderLayout.EAST);
        monitors.setOpaque(false);
        bottom.setOpaque(false);
        bottom.add(logPanel(), "log");
        bottom.add(alertPanel(), "alert");
        panel.add(top, BorderLayout.NORTH);
        panel.add(monitors, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel logPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(100, 150));
        JButton exit = button("Exit to Menu", DIM);
        exit.addActionListener(e -> exitToMenu());
        panel.add(logLabel, BorderLayout.CENTER);
        panel.add(row(exit), BorderLayout.EAST);
        return panel;
    }

    /** The red alarm: glowing eyes, what got in, and the five fix buttons. */
    private JPanel alertPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 8));
        panel.setBackground(new Color(70, 8, 8));
        panel.setBorder(BorderFactory.createLineBorder(RED, 3));
        panel.setPreferredSize(new Dimension(100, 150));
        fixButtons.setOpaque(false);
        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10));
        JButton guide = button("Guide", DIM);
        guide.setFont(new Font(FONT, Font.BOLD, 13));
        guide.addActionListener(e -> guideInGame()); // opens on the page of this halimaw
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(alertLabel, BorderLayout.CENTER);
        top.add(guide, BorderLayout.EAST);
        right.add(top, BorderLayout.NORTH);
        right.add(fixButtons, BorderLayout.CENTER);
        panel.add(alertPortrait, BorderLayout.WEST);
        panel.add(right, BorderLayout.CENTER);
        return panel;
    }

    /** Makes one "security monitor" for each device in the dorm. */
    private void buildMonitors() {
        monitors.removeAll();
        deviceMonitors.clear();
        for (Device d : game.getDorm().getDevices()) {
            DeviceMonitor m = new DeviceMonitor(d);
            deviceMonitors.add(m);
            monitors.add(m);
        }
    }

    private void beginNight() {
        hour = 0;
        nightLabel.setText("NIGHT " + game.getNight());
        refreshNight();
        ((CardLayout) bottom.getLayout()).show(bottom, "log");
        show("night");
        startHour();
    }

    private void refreshNight() {
        scoreLabel.setText("Score " + game.getDorm().getScore());
        for (DeviceMonitor m : deviceMonitors) {
            m.refresh();
        }
    }

    /** A new hour: update the clock, then let this hour's halimaw attack one by one. */
    private void startHour() {
        clockLabel.setText(Game.clock(hour).replace(":00", ""));
        hourAttacks = game.attacksAt(hour);
        attackIndex = 0;
        log(hourAttacks.isEmpty() ? "All quiet..." : "Something is moving in the dorm Wi-Fi...", TEXT);
        later(this::step);
    }

    /** One step of the night: the next attack, or the next hour if this hour is done. */
    private void step() {
        if (attackIndex < hourAttacks.size()) {
            attack(hourAttacks.get(attackIndex++));
        } else if (++hour < Game.HOURS) {
            startHour();
        } else {
            morning();
        }
    }

    private void attack(Halimaw h) {
        Device hit = game.attack(h);
        refreshNight();
        if (hit == null) {
            log("[BLOCKED] " + h.getName() + " could not get in.", GREEN);
            later(this::step);
        } else if (game.isOver()) {
            log(h.getName() + " got into the " + hit.getName() + "!", RED);
            later(this::showGameOver);
        } else {
            showAlert(h, hit);
        }
    }

    /** A halimaw got in: the clock stops until the player picks a fix. */
    private void showAlert(Halimaw h, Device hit) {
        alertHalimaw = h;
        alertPortrait.setHalimaw(h);
        alertLabel.setText("<html>" + h.getName().toUpperCase() + " (" + h.getAttack() + ") got into the "
                + hit.getName() + "!<br>How do you fix it?</html>");
        fixButtons.removeAll();
        for (Fix fix : Fix.values()) {
            JButton b = button("<html><div style='text-align:center;width:85px'>" + fix.getLabel() + "</div></html>", RED);
            b.setFont(new Font(FONT, Font.BOLD, 13));
            b.addActionListener(e -> chooseFix(h, hit, fix));
            fixButtons.add(b);
        }
        fixButtons.revalidate();
        ((CardLayout) bottom.getLayout()).show(bottom, "alert");
    }

    private void chooseFix(Halimaw h, Device hit, Fix fix) {
        boolean fixed = game.getDorm().fix(hit, h, fix);
        alertHalimaw = null;
        ((CardLayout) bottom.getLayout()).show(bottom, "log");
        refreshNight();
        log(fixed ? "Fixed! +" + Dorm.FIX_BONUS + " points."
                : "That did not work. The right fix was: " + h.getFix().getLabel() + ".", fixed ? GREEN : AMBER);
        later(this::step);
    }

    private void log(String text, Color color) {
        logLabel.setForeground(color);
        logLabel.setText(text);
    }

    /** Runs the next step after a short pause. */
    private void later(Runnable next) {
        timer = new Timer(STEP_DELAY, e -> next.run());
        timer.setRepeats(false);
        timer.start();
    }

    // =====================================================================
    // RESULT screen: 5 AM, YOU WIN!, GAME OVER
    // =====================================================================

    private JPanel resultScreen() {
        JPanel panel = dark(new BorderLayout(0, 20));
        panel.setBorder(BorderFactory.createEmptyBorder(140, 140, 80, 140));
        resultTitle.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(resultTitle, BorderLayout.NORTH);
        panel.add(resultText, BorderLayout.CENTER);
        panel.add(row(resultButton), BorderLayout.SOUTH);
        return panel;
    }

    private void showResult(String title, Color color, String text, String buttonText, Runnable next) {
        resultTitle.setText(title);
        resultTitle.setForeground(color);
        resultText.setText(text);
        resultButton.setText(buttonText);
        for (var l : resultButton.getActionListeners()) {
            resultButton.removeActionListener(l);
        }
        resultButton.addActionListener(e -> next.run());
        show("result");
    }

    /** 5 AM: the clock shows it for a moment, then the "you survived" screen. */
    private void morning() {
        clockLabel.setText("5 AM");
        log("5:00 AM. The halimaw go back to the dark. You are safe.", GREEN);
        later(this::survived);
    }

    private void survived() {
        int night = game.getNight();
        showResult("5:00 AM", GREEN, "\nThe halimaw go back to the dark.\nYou survived night " + night
                + ".\n\nScore: " + game.getDorm().getScore() + "/100", "Continue", this::afterMorning);
    }

    private void afterMorning() {
        game.endNight();
        if (game.isWon()) {
            showResult("YOU WIN!", GREEN, "\n" + game.getEndReason() + "\n\nFinal score: "
                    + game.getDorm().getScore() + "/100", "Back to Menu", () -> show("title"));
        } else {
            showStory();
        }
    }

    private void showGameOver() {
        showResult("GAME OVER", RED, "\n" + game.getEndReason() + "\n\nFinal score: "
                + game.getDorm().getScore() + "/100", "Back to Menu", () -> show("title"));
    }

    /** Leave the game anytime: asks first, stops the clock, and goes back to the title screen. */
    private void exitToMenu() {
        int answer = JOptionPane.showConfirmDialog(frame, "Quit this game and go back to the menu?\nUnsaved progress is lost.",
                "Exit to Menu", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            if (timer != null) {
                timer.stop();
            }
            show("title");
        }
    }

    // =====================================================================
    // info dialogs: Halimaw Guide, How to Play, Cipher Toolkit
    // =====================================================================

    private void info(String title, String text) {
        info(title, text, 640, 420);
    }

    private void info(String title, String text, int width, int height) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font(FONT, Font.PLAIN, 14));
        JOptionPane.showMessageDialog(frame, scroll(area, width, height), title, JOptionPane.PLAIN_MESSAGE);
    }

    private void openHelp() {
        JDialog dialog = new JDialog(frame, "How to Play", true);
        JLabel heading = label("HOW TO PLAY", 28, RED);
        heading.setHorizontalAlignment(SwingConstants.CENTER);

        JTextPane instructions = new JTextPane();
        instructions.setContentType("text/html");
        instructions.setText(helpText());
        instructions.setEditable(false);
        instructions.setForeground(TEXT);
        instructions.setBackground(PANEL);
        instructions.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JScrollPane text = new JScrollPane(instructions);
        text.setBorder(null);
        text.getViewport().setBackground(PANEL);
        text.getVerticalScrollBar().setUnitIncrement(16);

        JButton close = button("Close", RED);
        close.addActionListener(e -> dialog.dispose());

        JPanel content = dark(new BorderLayout(12, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));
        content.add(heading, BorderLayout.NORTH);
        content.add(text, BorderLayout.CENTER);
        content.add(row(close), BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.setSize(700, 500);
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
    }

    // =====================================================================
    // HALIMAW GUIDE: a book with one page for each halimaw.
    // It opens from the title screen, the evening, and even during the night.
    // =====================================================================

    /**
     * Opens the guide on the page of {@code first}.
     * If the night clock is running, it is paused until the guide is closed.
     *
     * @param inGame true to also show "YOUR DORM" (owned defense, chance to get in)
     */
    private void openGuide(Halimaw first, boolean inGame) {
        boolean paused = timer != null && timer.isRunning();
        if (paused) {
            timer.stop(); // pause the night
        }
        JDialog dialog = new JDialog(frame, "Halimaw Guide", true);
        Portrait big = new Portrait(250, 330, true);
        JLabel details = label("", 14, TEXT);
        details.setFont(new Font(FONT, Font.PLAIN, 14));
        details.setVerticalAlignment(SwingConstants.TOP);

        // Left side: one card for each halimaw. Click a card to open its page.
        JPanel cardsPanel = new JPanel(new GridLayout(0, 2, 8, 8));
        cardsPanel.setOpaque(false);
        List<JButton> cards = new ArrayList<>();
        for (Halimaw h : Halimaw.values()) {
            JButton card = button(h.getName(), DIM);
            card.setFont(new Font(FONT, Font.BOLD, 13));
            card.setBackground(PANEL);
            card.setIcon(new ImageIcon(Portrait.image(h, 130, 100)));
            card.setHorizontalTextPosition(SwingConstants.CENTER);
            card.setVerticalTextPosition(SwingConstants.BOTTOM);
            card.addActionListener(e -> showPage(h, inGame, big, details, cards));
            cards.add(card);
            cardsPanel.add(card);
        }

        // Right side: the page of the chosen halimaw.
        JPanel page = new JPanel(new BorderLayout(14, 8));
        page.setBackground(PANEL);
        page.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        big.setOpaque(false);
        page.add(big, BorderLayout.WEST);
        JScrollPane text = new JScrollPane(details);
        text.setBorder(null);
        text.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        text.getViewport().setBackground(PANEL);
        text.getVerticalScrollBar().setUnitIncrement(16);
        page.add(text, BorderLayout.CENTER);

        JLabel heading = label("HALIMAW GUIDE", 28, RED);
        heading.setHorizontalAlignment(SwingConstants.CENTER);
        JButton close = button(paused ? "Back to the Night" : "Close", RED);
        close.addActionListener(e -> dialog.dispose());

        JPanel all = dark(new BorderLayout(12, 10));
        all.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));
        all.add(heading, BorderLayout.NORTH);
        all.add(cardsPanel, BorderLayout.WEST);
        all.add(page, BorderLayout.CENTER);
        all.add(row(close), BorderLayout.SOUTH);

        showPage(first, inGame, big, details, cards);
        dialog.setContentPane(all);
        dialog.setSize(1060, 700);
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true); // waits here until the guide is closed
        if (paused) {
            timer.start(); // continue the night
        }
    }

    /** Fills the page: what the halimaw does and how to beat it. */
    private void showPage(Halimaw h, boolean inGame, Portrait big, JLabel details, List<JButton> cards) {
        big.setHalimaw(h);
        for (Halimaw other : Halimaw.values()) { // the chosen card gets a border in its halimaw's color
            Color border = other == h ? Portrait.color(h) : DIM;
            cards.get(other.ordinal()).setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(border, other == h ? 3 : 2),
                    BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        }
        StringBuilder s = new StringBuilder("<html><div style='width:290px'>");
        s.append("<font size='6' color='").append(Portrait.hex(h)).append("'><b>")
                .append(h.getName().toUpperCase()).append("</b></font><br>");
        s.append("Real attack: <b>").append(h.getAttack()).append("</b><br>");
        s.append("Attacks: ").append(targets(h)).append("<br>");
        s.append("On the camera: <font color='#dc2d2d'><b>").append(cameraStatus(h)).append("</b></font><br>");
        if (inGame && game != null) {
            Dorm dorm = game.getDorm();
            s.append("<font color='#46c86e'><b>YOUR DORM:</b></font> ").append(h.getDefense())
                    .append(dorm.hasDefense(h) ? ": OWNED" : ": not bought yet")
                    .append(String.format(". Chance to get in tonight: %d%%.<br>", percent(dorm.chance(h))));
        }
        s.append("<br>");

        s.append("<font color='#ebaa3c'><b>WHAT IT DOES</b></font><br>").append(h.getDescription()).append("<br>");
        s.append("Its coded message may say: <i>\"Tonight we ").append(h.getIntel()).append(".\"</i><br><br>");

        s.append("<font color='#46c86e'><b>HOW TO BEAT IT</b></font><br>");
        s.append("1. Before the night, buy <b>").append(h.getDefense())
                .append(String.format("</b> (PHP %,d). ", h.getPrice())).append(h.getDefenseInfo())
                .append(String.format(" Its chance to get in drops from %d%% to %d%%.<br>",
                        percent(Dorm.CHANCE), percent(Dorm.DEFENDED_CHANCE)));
        s.append("2. Decrypt the coded message. If it warns about this halimaw, its chance is cut in half tonight.<br>");
        s.append("3. If it gets in, click <b>").append(h.getFix().getLabel())
                .append(String.format("</b>. The right fix gives back %d health and %d points.<br><br>",
                        Dorm.DAMAGE, Dorm.FIX_BONUS));

        s.append("<font color='#dc2d2d'><b>DANGER</b></font><br>")
                .append(String.format("Each break-in: -%d device health and -%d score.", Dorm.DAMAGE, Dorm.BREACH_PENALTY));
        details.setText(s.append("</div></html>").toString());
    }

    /** The names of the devices this halimaw can attack, e.g. "Wi-Fi Router". */
    private static String targets(Halimaw h) {
        List<String> names = new ArrayList<>();
        for (Device d : new Dorm(new java.util.Random(0)).getDevices()) {
            if (h.getTarget().isInstance(d)) {
                names.add(d.getName());
            }
        }
        return String.join(", ", names);
    }

    /** What a device shows after this halimaw gets in, e.g. "HIJACKED". Uses a test device. */
    private static String cameraStatus(Halimaw h) {
        for (Device d : new Dorm(new java.util.Random(0)).getDevices()) {
            if (h.getTarget().isInstance(d)) {
                d.takeDamage(h, Dorm.DAMAGE);
                return d.getStatus();
            }
        }
        return "";
    }

    private static int percent(double chance) {
        return (int) Math.round(chance * 100);
    }

    private static String helpText() {
        return "<html><body style='font-family:monospace; font-size:15pt; color:#D7DEE8'>"
                + "<p>Every evening you get an allowance.</p>" 
                + "<p>Buy defenses: each one weakens one halimaw.</p>"
                + "<p><font color='#DC2D2D'>From 12 AM to 4 AM the halimaw attack by themselves.</font><br>"
                + "Each gets in 60% of the time, or 20% if you own its defense. Decrypting a strange "
                + "message halves the chance of tonight's main halimaw.</p>"
                + "<p><font color='#DC2D2D'>When one gets in: -12 points and the device is damaged.</font> </p>"
                + "<p>Click the right fix to repair it and get 6 points back.</p>"
                + "<p><font color='#46C86E'>Win:</font> survive all 5 nights.<br>"
                + "<font color='#DC2D2D'>Lose:</font> your laptop is destroyed or your score hits 0.</p>"
                + "<p style='margin-top:18pt'><font color='#46C86E'>Easy:</font> PHP 1,000 every night.<br>"
                + "<font color='#DC2D2D'>Hard:</font> PHP 700 and one more attack every night.</p>"
                + "<p>Click <font color='#EBAA3C'>'Exit to Menu'</font> at any time to leave the game.</p>"
                + "</body></html>";
    }

    /** Encrypt, decrypt or crack any text, using CipherFactory and CipherStrategy. */
    private void toolkit() {
        JComboBox<String> cipher = new JComboBox<>(CipherFactory.NAMES);
        JTextField text = new JTextField(30);
        JTextField key = new JTextField(10);
        JTextArea out = new JTextArea(3, 40);
        out.setLineWrap(true);
        out.setEditable(false);
        JButton enc = new JButton("Encrypt");
        JButton dec = new JButton("Decrypt");
        JButton crack = new JButton("Crack Caesar");
        enc.addActionListener(e -> runTool(out, () -> CipherFactory.create((String) cipher.getSelectedItem())
                .encrypt(text.getText(), key.getText())));
        dec.addActionListener(e -> runTool(out, () -> CipherFactory.create((String) cipher.getSelectedItem())
                .decrypt(text.getText(), key.getText())));
        crack.addActionListener(e -> runTool(out, () -> "Most likely key: " + CaesarCipher.crack(text.getText())));
        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(row(new JLabel("Cipher:"), cipher, new JLabel("Key:"), key));
        panel.add(row(new JLabel("Text:"), text));
        panel.add(row(enc, dec, crack));
        panel.add(new JScrollPane(out));
        JOptionPane.showMessageDialog(frame, panel, "Cipher Toolkit", JOptionPane.PLAIN_MESSAGE);
    }

    private static void runTool(JTextArea out, java.util.function.Supplier<String> action) {
        try {
            out.setText(action.get());
        } catch (IllegalArgumentException e) {
            out.setText("Error: " + e.getMessage());
        }
    }

    // =====================================================================
    // two small drawn parts
    // =====================================================================

    /** A device shown like a security monitor: name, integrity bar and status, with scan lines. */
    private static class DeviceMonitor extends JPanel {
        private static final long serialVersionUID = 1L;
        private final transient Device device;
        private final JLabel status = label("", 15, GREEN);
        private final JProgressBar bar = new JProgressBar(0, 100);

        DeviceMonitor(Device device) {
            super(new BorderLayout(0, 6));
            this.device = device;
            setBackground(PANEL);
            setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            bar.setStringPainted(true);
            add(label(device.getName(), 16, TEXT), BorderLayout.NORTH);
            add(status, BorderLayout.CENTER);
            add(bar, BorderLayout.SOUTH);
        }

        void refresh() {
            boolean ok = device.getIntegrity() == 100;
            Color color = device.getIntegrity() == 0 ? RED : ok ? GREEN : AMBER;
            status.setText(device.getStatus());
            status.setForeground(ok ? GREEN : RED);
            bar.setValue(device.getIntegrity());
            bar.setForeground(color);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(color, 2),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        }

        /** Draws faint scan lines over the monitor, like an old CCTV screen. */
        @Override
        public void paint(Graphics g) {
            super.paint(g);
            g.setColor(new Color(255, 255, 255, 14));
            for (int y = 0; y < getHeight(); y += 3) {
                g.drawLine(0, y, getWidth(), y);
            }
        }
    }

    /**
     * The picture of a halimaw (from the halimaw folder, e.g. kapre.jpg).
     * If a picture file is missing, a simple drawing is shown instead.
     * With no halimaw set, it shows only red eyes in the dark.
     */
    private static class Portrait extends JComponent {
        private static final long serialVersionUID = 1L;
        private static final Map<Halimaw, Image> PICTURES = new EnumMap<>(Halimaw.class); // loaded once
        private Halimaw halimaw;
        private final boolean whole; // true: show the whole picture; false: zoom in on the face

        Portrait(int width, int height, boolean whole) {
            setPreferredSize(new Dimension(width, height));
            this.whole = whole;
        }

        void setHalimaw(Halimaw h) {
            halimaw = h;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Image picture = picture(halimaw);
            if (picture == null) {
                draw((Graphics2D) g, halimaw, getWidth(), getHeight());
            } else {
                paintPicture((Graphics2D) g, halimaw, picture, getWidth(), getHeight(), whole);
            }
        }

        /** A small picture zoomed in on the face, for the guide's cards. */
        static BufferedImage image(Halimaw h, int width, int height) {
            BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            Image picture = picture(h);
            if (picture == null) {
                draw(g, h, width, height);
            } else {
                paintPicture(g, h, picture, width, height, false);
            }
            g.dispose();
            return img;
        }

        /** The picture file of each halimaw: the creature from folklore it is named after. */
        static String fileName(Halimaw h) {
            switch (h) {
                case TIKBALINK: return "tikbalang.jpg";
                case KAPREFORCE: return "kapre.jpg";
                case MANANANGGALWARE: return "manananggal.jpg";
                case MANGKUKULOCK: return "mangkukulam.jpg";
                case SQLIGBIN: return "sigbin.jpg";
                default: return "duwende.jpg"; // DDOSWENDE
            }
        }

        /** Where the face is in each picture (0.0 to 1.0 across and down), for zooming in. */
        static double[] face(Halimaw h) {
            switch (h) {
                case TIKBALINK: return new double[] {0.51, 0.14};
                case KAPREFORCE: return new double[] {0.68, 0.22};
                case MANANANGGALWARE: return new double[] {0.44, 0.15};
                case MANGKUKULOCK: return new double[] {0.48, 0.20};
                case SQLIGBIN: return new double[] {0.76, 0.50};
                default: return new double[] {0.38, 0.35}; // DDOSWENDE
            }
        }

        /**
         * Loads a picture once. It looks inside the game (the JAR) first, then in the
         * cyberbantay/halimaw folder next to the source code. Returns null if it is not found.
         */
        static Image picture(Halimaw h) {
            if (h == null) {
                return null;
            }
            if (!PICTURES.containsKey(h)) {
                Image img = null;
                try {
                    java.net.URL url = GameWindow.class.getResource("halimaw/" + fileName(h));
                    if (url != null) {
                        img = ImageIO.read(url);
                    } else {
                        for (String folder : new String[] {"cyberbantay/halimaw/", "src/main/resources/cyberbantay/halimaw/"}) {
                            File file = new File(folder + fileName(h));
                            if (file.exists()) {
                                img = ImageIO.read(file);
                                break;
                            }
                        }
                    }
                } catch (IOException e) {
                    img = null; // fall back to the drawing
                }
                PICTURES.put(h, img);
            }
            return PICTURES.get(h);
        }

        /**
         * Draws a picture in a box.
         * whole = true: the whole picture fits inside, with a border in the halimaw's color.
         * whole = false: the picture fills the box, zoomed in so the face stays in view.
         */
        static void paintPicture(Graphics2D original, Halimaw h, Image picture, int width, int height, boolean whole) {
            Graphics2D g = (Graphics2D) original.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            int pw = picture.getWidth(null);
            int ph = picture.getHeight(null);
            double scale = whole ? Math.min((double) width / pw, (double) height / ph)
                    : Math.max((double) width / pw, (double) height / ph) * 1.6; // 1.6 = zoom in on the face
            int w = (int) Math.round(pw * scale);
            int ht = (int) Math.round(ph * scale);
            int x;
            int y;
            if (whole) {
                x = (width - w) / 2;
                y = (height - ht) / 2;
            } else {
                double[] face = face(h);
                x = clamp((int) (width / 2.0 - face[0] * w), width - w, 0);
                y = clamp((int) (height / 2.0 - face[1] * ht), height - ht, 0);
            }
            g.clipRect(0, 0, width, height);
            g.drawImage(picture, x, y, w, ht, null);
            if (whole) {
                g.setColor(color(h));
                g.setStroke(new BasicStroke(3));
                g.drawRect(x + 1, y + 1, w - 3, ht - 3);
            }
            g.dispose();
        }

        private static int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(max, value));
        }

        /** Each halimaw has its own eye color. */
        static Color color(Halimaw h) {
            if (h == null) {
                return new Color(255, 60, 50);
            }
            switch (h) {
                case TIKBALINK: return new Color(245, 205, 60);
                case KAPREFORCE: return new Color(245, 140, 50);
                case MANANANGGALWARE: return new Color(255, 60, 50);
                case MANGKUKULOCK: return new Color(185, 100, 255);
                case SQLIGBIN: return new Color(80, 225, 110);
                default: return new Color(60, 215, 235); // DDOSWENDE
            }
        }

        /** The color as HTML text, e.g. "#ff3c32". */
        static String hex(Halimaw h) {
            return String.format("#%06x", color(h).getRGB() & 0xFFFFFF);
        }

        /** Draws in a 100 x 100 box, scaled to fit the space. */
        static void draw(Graphics2D original, Halimaw h, int width, int height) {
            Graphics2D g = (Graphics2D) original.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double scale = Math.min(width, height) / 100.0;
            g.translate((width - 100 * scale) / 2, (height - 100 * scale) / 2);
            g.scale(scale, scale);
            Color eye = color(h);
            Color body = new Color(52, 56, 70);
            g.setColor(body);
            if (h == null) {
                eye(g, 22, 44, 20, 12, eye);
                eye(g, 58, 44, 20, 12, eye);
            } else {
                switch (h) {
                    case TIKBALINK: // a long horse face and a fishing hook (phishing)
                        g.fillRoundRect(36, 6, 28, 88, 26, 26);
                        g.fillPolygon(new int[] {36, 24, 38}, new int[] {12, 40, 50}, 3);
                        eye(g, 39, 30, 9, 6, eye);
                        eye(g, 53, 30, 9, 6, eye);
                        g.setColor(eye);
                        g.setStroke(new BasicStroke(3));
                        g.drawLine(82, 14, 82, 64);
                        g.drawArc(70, 56, 16, 16, 0, -200);
                        break;
                    case KAPREFORCE: // a giant head with a cigar, and a hidden password
                        g.fillOval(14, 4, 72, 76);
                        eye(g, 30, 30, 14, 9, eye);
                        eye(g, 56, 30, 14, 9, eye);
                        g.setColor(new Color(120, 80, 50));
                        g.fillRect(56, 58, 26, 6);
                        g.setColor(eye);
                        g.fillOval(80, 57, 8, 8);
                        g.setFont(new Font(FONT, Font.BOLD, 16));
                        g.drawString("* * * *", 22, 96);
                        break;
                    case MANANANGGALWARE: // a flying head with bat wings
                        g.fillOval(38, 28, 24, 30);
                        g.fillPolygon(new int[] {40, 4, 12, 2, 40}, new int[] {38, 12, 40, 62, 54}, 5);
                        g.fillPolygon(new int[] {60, 96, 88, 98, 60}, new int[] {38, 12, 40, 62, 54}, 5);
                        eye(g, 41, 38, 8, 6, eye);
                        eye(g, 51, 38, 8, 6, eye);
                        g.setColor(eye);
                        g.drawLine(46, 58, 44, 80);
                        g.drawLine(54, 58, 56, 80);
                        break;
                    case MANGKUKULOCK: // a hooded witch holding a padlock (ransomware)
                        g.fillPolygon(new int[] {50, 88, 12}, new int[] {2, 92, 92}, 3);
                        g.setColor(Color.BLACK);
                        g.fillOval(34, 34, 32, 30);
                        eye(g, 38, 44, 9, 6, eye);
                        eye(g, 53, 44, 9, 6, eye);
                        g.setColor(eye);
                        g.setStroke(new BasicStroke(3));
                        g.drawArc(43, 64, 14, 16, 0, 180);
                        g.fillRect(40, 72, 20, 15);
                        break;
                    case SQLIGBIN: // a low, sneaky animal typing a database command
                        g.fillOval(10, 46, 66, 34);
                        g.fillOval(56, 28, 32, 30);
                        g.fillPolygon(new int[] {58, 62, 68}, new int[] {34, 14, 30}, 3);
                        g.fillPolygon(new int[] {76, 84, 86}, new int[] {30, 12, 34}, 3);
                        eye(g, 62, 38, 8, 6, eye);
                        eye(g, 75, 38, 8, 6, eye);
                        g.setColor(eye);
                        g.setFont(new Font(FONT, Font.BOLD, 11));
                        g.drawString("' OR 1=1 --", 6, 96);
                        break;
                    default: // DDOSWENDE: a crowd of tiny duwende with pointed hats
                        for (int i = 0; i < 6; i++) {
                            int x = 6 + (i % 3) * 32;
                            int y = 14 + (i / 3) * 42;
                            g.setColor(body);
                            g.fillPolygon(new int[] {x + 12, x + 24, x}, new int[] {y, y + 14, y + 14}, 3);
                            g.fillOval(x, y + 12, 24, 22);
                            eye(g, x + 4, y + 19, 6, 5, eye);
                            eye(g, x + 14, y + 19, 6, 5, eye);
                        }
                        break;
                }
            }
            g.dispose();
        }

        /** One glowing eye. */
        private static void eye(Graphics2D g, int x, int y, int w, int h, Color color) {
            for (int glow = 8; glow > 0; glow -= 2) {
                g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 45));
                g.fillOval(x - glow / 2, y - glow / 2, w + glow, h + glow);
            }
            g.setColor(color);
            g.fillOval(x, y, w, h);
            g.setColor(Color.BLACK);
            g.fillOval(x + w / 2 - 1, y + 1, Math.max(2, w / 4), h - 2);
        }
    }
}
