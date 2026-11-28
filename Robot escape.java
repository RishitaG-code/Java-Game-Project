import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Random;

class Robot {
    private String name;
    private int stars;
    private int codeDigit;

    public Robot(String name) {
        this.name = name;
        stars = 0;
        codeDigit = -1;
    }

    public String getName() { return name; }
    public int getStars() { return stars; }
    public int getCodeDigit() { return codeDigit; }

    public String getShortName() {
        int space = name.indexOf(" ");
        if (space >= 0 && space < name.length() - 1) {
            return name.substring(space + 1);
        }
        return name;
    }

    public void addStars(int earned) { stars += earned; }
    public void setCodeDigit(int d) { codeDigit = d; }
}

class EscapeRoom {
    private int roomNumber;
    private String roomName;
    private int timeLimit;
    private int timeRemaining;
    private boolean completed;

    public EscapeRoom(int roomNumber, String roomName, int timeLimit) {
        this.roomNumber = roomNumber;
        this.roomName = roomName;
        this.timeLimit = timeLimit;
        timeRemaining = timeLimit;
        completed = false;
    }

    public int getRoomNumber() { return roomNumber; }
    public String getRoomName() { return roomName; }
    public int getTimeRemaining() { return timeRemaining; }
    public int getTimeLimit() { return timeLimit; }
    public boolean isCompleted() { return completed; }

    public void tick() {
        if (timeRemaining > 0) timeRemaining--;
    }

    public void reset() {
        timeRemaining = timeLimit;
        completed = false;
    }

    public void complete() { completed = true; }

    public int calculateStars() {
        double ratio = (double) timeRemaining / timeLimit;
        if (ratio >= 0.6) return 3;
        else if (ratio >= 0.3) return 2;
        else return 1;
    }

    public String starDisplay(int count) {
        String s = "";
        for (int i = 0; i < count; i++) s += "★";
        for (int i = count; i < 3; i++) s += "☆";
        return s;
    }
}

public class RobotEscapeGame extends JFrame {
    private Robot player1, player2;
    private EscapeRoom[] rooms;
    private EscapeRoom currentRoom;
    private int roomIndex;
    private int currentPlayer;
    private int charge;
    private int totalTime;
    private int totalStars;
    private int[] codeDigits;
    private int attempts;
    private boolean gameOver, gameStarted, challengeActive;

    // Room 1 (Simon Says)
    private ArrayList<Integer> simonSequence;
    private int simonInputIndex;
    private int simonRound;
    private boolean simonFlashing;
    private JButton[] simonButtons;

    // Room 2 (Lever Puzzle)
    private int[] leverOrder;
    private int leverClickIndex;
    private String[] leverClues;
    private JButton[] leverButtons;

    // Room 3 (Laser Grid)
    private int dodgeRound;
    private int suspicion;
    private boolean[] laserTiles;
    private JButton[] gridButtons;

    // Timers
    private javax.swing.Timer gameTimer;
    private javax.swing.Timer animTimer;

    // GUI
    private JTextArea display;
    private JPanel gamePanel;
    private JPanel buttonPanel;
    private JLabel timerLabel, roomTimerLabel, playerLabel, scoreLabel, roomLabel;
    private JProgressBar chargeBar, suspicionBar;
    private JTextField codeInput;

    private final Color BG = new Color(15, 20, 35);
    private final Color PANEL_BG = new Color(28, 35, 55);
    private final Color ACCENT = new Color(0, 180, 255);
    private final Color SUCCESS = new Color(0, 220, 110);
    private final Color DANGER = new Color(240, 55, 65);
    private final Color WARNING = new Color(250, 195, 50);

    private final Color[] SIMON_DIM = {
        new Color(140, 35, 35), new Color(35, 80, 140),
        new Color(35, 120, 60), new Color(150, 125, 25)
    };
    private final Color[] SIMON_BRIGHT = {
        new Color(255, 70, 70), new Color(70, 150, 255),
        new Color(70, 230, 120), new Color(255, 220, 60)
    };
    private final String[] SIMON_NAMES = {"RED", "BLUE", "GREEN", "YELLOW"};

    private final Color[] LEVER_COLORS = {
        new Color(220, 55, 55), new Color(55, 130, 220),
        new Color(55, 190, 100), new Color(230, 190, 40)
    };
    private final String[] LEVER_NAMES = {"RED", "BLUE", "GREEN", "YELLOW"};

    private final Random random = new Random();

    public RobotEscapeGame() {
        player1 = new Robot("ROBOT ALPHA");
        player2 = new Robot("ROBOT BETA");
        rooms = new EscapeRoom[]{
            new EscapeRoom(1, "MEMORY SEQUENCE", 60),
            new EscapeRoom(2, "LEVER PUZZLE", 90),
            new EscapeRoom(3, "LASER GRID", 60)
        };
        roomIndex = 0;
        currentPlayer = 1;
        charge = 0;
        totalTime = 300;
        totalStars = 0;
        codeDigits = new int[3];
        attempts = 3;
        gameOver = false;
        gameStarted = false;
        challengeActive = false;
        simonSequence = new ArrayList<>();
        simonRound = 0;
        dodgeRound = 0;
        suspicion = 0;

        setTitle("THE LAST ESCAPE");
        setSize(900, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(0, 0));

        buildUI();
        showOpening();
        setVisible(true);
    }

    // ==================== UI SETUP ====================

    private void buildUI() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(BG);
        topPanel.setBorder(BorderFactory.createEmptyBorder(12, 20, 5, 20));

        JLabel title = new JLabel("THE LAST ESCAPE", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 32));
        title.setForeground(Color.WHITE);
        topPanel.add(title, BorderLayout.NORTH);

        roomLabel = new JLabel("", SwingConstants.CENTER);
        roomLabel.setFont(new Font("Arial", Font.BOLD, 16));
        roomLabel.setForeground(ACCENT);
        topPanel.add(roomLabel, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        display = new JTextArea();
        display.setEditable(false);
        display.setLineWrap(true);
        display.setWrapStyleWord(true);
        display.setBackground(PANEL_BG);
        display.setForeground(Color.WHITE);
        display.setFont(new Font("Monospaced", Font.PLAIN, 15));
        display.setMargin(new Insets(20, 25, 20, 25));
        JScrollPane scroll = new JScrollPane(display);
        scroll.setBorder(BorderFactory.createEmptyBorder(5, 20, 5, 20));

        gamePanel = new JPanel(new BorderLayout(0, 10));
        gamePanel.setBackground(BG);
        gamePanel.add(scroll, BorderLayout.CENTER);
        add(gamePanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 5));
        bottomPanel.setBackground(BG);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(5, 20, 12, 20));

        JPanel statusPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        statusPanel.setBackground(BG);
        timerLabel = makeLabel("TIME: 5:00", WARNING);
        roomTimerLabel = makeLabel("ROOM: --", Color.WHITE);
        playerLabel = makeLabel("PLAYER: --", ACCENT);
        scoreLabel = makeLabel("STARS: 0", WARNING);
        statusPanel.add(timerLabel);
        statusPanel.add(roomTimerLabel);
        statusPanel.add(playerLabel);
        statusPanel.add(scoreLabel);
        bottomPanel.add(statusPanel, BorderLayout.NORTH);

        JPanel barPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        barPanel.setBackground(BG);

        chargeBar = new JProgressBar(0, 100);
        chargeBar.setStringPainted(true);
        chargeBar.setString("DOOR CHARGE: 0%");
        chargeBar.setForeground(SUCCESS);
        chargeBar.setBackground(PANEL_BG);
        chargeBar.setBorderPainted(false);
        chargeBar.setPreferredSize(new Dimension(0, 22));
        barPanel.add(chargeBar);

        suspicionBar = new JProgressBar(0, 100);
        suspicionBar.setStringPainted(true);
        suspicionBar.setString("SUSPICION: 0%");
        suspicionBar.setForeground(DANGER);
        suspicionBar.setBackground(PANEL_BG);
        suspicionBar.setBorderPainted(false);
        suspicionBar.setPreferredSize(new Dimension(0, 22));
        suspicionBar.setVisible(false);
        barPanel.add(suspicionBar);

        bottomPanel.add(barPanel, BorderLayout.CENTER);

        buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 10));
        buttonPanel.setBackground(BG);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JLabel makeLabel(String text, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setForeground(color);
        l.setFont(new Font("Arial", Font.BOLD, 14));
        return l;
    }

    private JButton makeButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Arial", Font.BOLD, 15));
        b.setForeground(Color.WHITE);
        b.setBackground(bg);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        return b;
    }

    private void addButton(String text, Color bg, ActionListener action) {
        JButton b = makeButton(text, bg);
        b.addActionListener(action);
        buttonPanel.add(b);
    }

    private void refreshUI() {
        buttonPanel.revalidate();
        buttonPanel.repaint();
        gamePanel.revalidate();
        gamePanel.repaint();
        revalidate();
        repaint();
    }

    private void updateStatus() {
        int mins = totalTime / 60;
        int secs = totalTime % 60;
        timerLabel.setText(String.format("TIME: %d:%02d", mins, secs));
        timerLabel.setForeground(totalTime <= 60 ? DANGER : WARNING);

        if (currentRoom != null) {
            roomTimerLabel.setText("ROOM: " + currentRoom.getTimeRemaining() + "s");
            roomTimerLabel.setForeground(
                currentRoom.getTimeRemaining() <= 10 ? DANGER : Color.WHITE);
        } else {
            roomTimerLabel.setText("ROOM: --");
        }

        String pName = currentPlayer == 1 ? player1.getShortName() : player2.getShortName();
        playerLabel.setText("PLAYER: " + pName);
        scoreLabel.setText("STARS: " + totalStars);
        chargeBar.setValue(charge);
        chargeBar.setString("DOOR CHARGE: " + charge + "%");
        suspicionBar.setValue(suspicion);
        suspicionBar.setString("SUSPICION: " + suspicion + "%");
    }

    // ==================== GAME FLOW ====================

    private void showOpening() {
        buttonPanel.removeAll();
        roomLabel.setText("");
        suspicionBar.setVisible(false);
        display.setText(
            "======= FACTORY SYSTEM ALERT =======\n\n" +
            "Two robots have been scheduled for\n" +
            "scrapping at midnight.\n\n" +
            "You are trapped inside an automated factory.\n" +
            "Your only chance: escape before the clock\n" +
            "runs out.\n\n" +
            "YOUR MISSION:\n" +
            "  Complete three escape rooms\n" +
            "  Collect one code digit from each room\n" +
            "  Enter the full code to unlock the exit\n\n" +
            "ROBOTS:\n" +
            "  Player 1 ---- ROBOT ALPHA\n" +
            "  Player 2 ---- ROBOT BETA\n\n" +
            "RULES:\n" +
            "  Each room has its own time limit\n" +
            "  Total game time: 5 minutes\n" +
            "  Failed rooms restart from scratch\n" +
            "  Earn up to 3 stars per room\n\n" +
            "Can you escape before midnight?"
        );
        updateStatus();
        addButton("START GAME", SUCCESS, e -> startGame());
        refreshUI();
    }

    private void startGame() {
        if (gameStarted || gameOver) return;
        gameStarted = true;

        gameTimer = new javax.swing.Timer(1000, e -> {
            if (gameOver) return;
            totalTime--;
            if (challengeActive && currentRoom != null && !currentRoom.isCompleted()) {
                currentRoom.tick();
            }
            updateStatus();
            if (totalTime <= 0) {
                endGame(false);
            } else if (challengeActive && currentRoom != null
                       && currentRoom.getTimeRemaining() <= 0) {
                restartRoom("TIME'S UP!");
            }
        });
        gameTimer.start();
        startRoom();
    }

    private void startRoom() {
        if (gameOver) return;
        stopAnimTimer();
        currentRoom = rooms[roomIndex];
        currentRoom.reset();
        charge = 0;
        suspicion = 0;
        currentPlayer = 1;
        challengeActive = false;
        simonSequence.clear();
        simonRound = 0;
        simonFlashing = false;
        dodgeRound = 0;
        suspicionBar.setVisible(roomIndex == 2);
        showRoomInstructions();
    }

    private void showRoomInstructions() {
        buttonPanel.removeAll();
        roomLabel.setText("ROOM " + (roomIndex + 1) + "/3: " + currentRoom.getRoomName());
        roomLabel.setForeground(ACCENT);
        updateStatus();

        if (roomIndex == 0) {
            display.setText(
                "=== ROOM 1: MEMORY SEQUENCE ===\n\n" +
                "The control panel is flickering!\n" +
                "Override it by repeating color sequences.\n\n" +
                "HOW TO PLAY:\n" +
                "  Four colored buttons will flash in order\n" +
                "  Watch carefully, memorize the sequence\n" +
                "  Then click the buttons to repeat it\n" +
                "  Each round adds one more color\n\n" +
                "TURNS:\n" +
                "  ALPHA enters rounds 1, 3, and 5\n" +
                "  BETA  enters rounds 2 and 4\n\n" +
                "  Wrong sequence = restart from round 1\n" +
                "  Complete 5 rounds to unlock the door!\n\n" +
                "  Time limit: 60 seconds"
            );
        } else if (roomIndex == 1) {
            display.setText(
                "=== ROOM 2: LEVER PUZZLE ===\n\n" +
                "Four levers control the lock system.\n" +
                "Pull them in the correct order!\n\n" +
                "HOW TO PLAY:\n" +
                "  Read the clues on screen\n" +
                "  Talk with your partner\n" +
                "  Click the levers in the right order\n\n" +
                "  Wrong order = new puzzle + reset\n" +
                "  Both players work together!\n\n" +
                "  Time limit: 90 seconds"
            );
        } else {
            display.setText(
                "=== ROOM 3: LASER GRID ===\n\n" +
                "The hallway is protected by laser sensors!\n" +
                "Step carefully to avoid detection.\n\n" +
                "HOW TO PLAY:\n" +
                "  A grid of 6 tiles appears\n" +
                "  Laser tiles flash RED briefly\n" +
                "  Memorize which tiles have lasers!\n" +
                "  Then click SAFE tiles to move through\n\n" +
                "  ALPHA clicks first, then BETA\n\n" +
                "  Hit a laser = suspicion +20%\n" +
                "  Suspicion at 100% = room restarts\n" +
                "  Survive 5 rounds to unlock the door!\n\n" +
                "  Time limit: 60 seconds"
            );
        }

        addButton("ENTER ROOM", SUCCESS, e -> beginChallenge());
        refreshUI();
    }

    private void beginChallenge() {
        if (gameOver || currentRoom == null || currentRoom.isCompleted() || challengeActive) return;
        challengeActive = true;

        if (roomIndex == 0) startSimonSays();
        else if (roomIndex == 1) startLeverPuzzle();
        else startLaserGrid();
    }

    // ==================== ROOM 1: MEMORY SEQUENCE ====================

    private void startSimonSays() {
        buttonPanel.removeAll();

        JPanel simonPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        simonPanel.setBackground(BG);
        simonPanel.setBorder(BorderFactory.createEmptyBorder(10, 30, 15, 30));

        simonButtons = new JButton[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            simonButtons[i] = new JButton(SIMON_NAMES[i]);
            simonButtons[i].setFont(new Font("Arial", Font.BOLD, 16));
            simonButtons[i].setForeground(Color.WHITE);
            simonButtons[i].setBackground(SIMON_DIM[i]);
            simonButtons[i].setOpaque(true);
            simonButtons[i].setBorderPainted(false);
            simonButtons[i].setFocusPainted(false);
            simonButtons[i].setCursor(new Cursor(Cursor.HAND_CURSOR));
            simonButtons[i].setPreferredSize(new Dimension(150, 100));
            simonButtons[i].setEnabled(false);
            simonButtons[i].addActionListener(e -> handleSimonClick(idx));
            simonPanel.add(simonButtons[i]);
        }

        buttonPanel.add(simonPanel);
        refreshUI();
        nextSimonRound();
    }

    private void nextSimonRound() {
        if (gameOver || !challengeActive) return;

        simonRound++;
        if (simonRound > 5) {
            charge = 100;
            updateStatus();
            completeRoom();
            return;
        }

        simonSequence.add(random.nextInt(4));
        currentPlayer = (simonRound % 2 == 1) ? 1 : 2;
        String who = currentPlayer == 1 ? "ROBOT ALPHA" : "ROBOT BETA";

        display.setText(
            "ROOM 1: MEMORY SEQUENCE\n\n" +
            "Round " + simonRound + " of 5   |   Sequence length: " +
            simonSequence.size() + "\n\n" +
            who + "'s turn\n\n" +
            "WATCH THE SEQUENCE..."
        );
        updateStatus();
        setSimonEnabled(false);

        // Flash the sequence after a short pause
        stopAnimTimer();
        simonFlashing = true;
        final int[] flashIdx = {-1};
        int speed = simonRound <= 3 ? 650 : 450;

        animTimer = new javax.swing.Timer(speed, e -> {
            if (!challengeActive || gameOver) {
                ((javax.swing.Timer) e.getSource()).stop();
                animTimer = null;
                return;
            }

            // Dim previous button
            if (flashIdx[0] >= 0 && flashIdx[0] < simonSequence.size()) {
                int prev = simonSequence.get(flashIdx[0]);
                simonButtons[prev].setBackground(SIMON_DIM[prev]);
            }

            flashIdx[0]++;

            if (flashIdx[0] < simonSequence.size()) {
                int curr = simonSequence.get(flashIdx[0]);
                simonButtons[curr].setBackground(SIMON_BRIGHT[curr]);
            } else {
                ((javax.swing.Timer) e.getSource()).stop();
                animTimer = null;
                simonFlashing = false;
                simonInputIndex = 0;
                setSimonEnabled(true);
                display.append("\n\nYOUR TURN! Repeat the sequence.");
            }
        });
        animTimer.setInitialDelay(600);
        animTimer.start();
    }

    private void handleSimonClick(int colorIdx) {
        if (simonFlashing || !challengeActive || gameOver) return;

        // Brief click feedback
        simonButtons[colorIdx].setBackground(SIMON_BRIGHT[colorIdx]);
        javax.swing.Timer fb = new javax.swing.Timer(200, e -> {
            ((javax.swing.Timer) e.getSource()).stop();
            if (simonButtons != null && colorIdx < simonButtons.length) {
                simonButtons[colorIdx].setBackground(SIMON_DIM[colorIdx]);
            }
        });
        fb.setRepeats(false);
        fb.start();

        if (colorIdx == simonSequence.get(simonInputIndex)) {
            simonInputIndex++;
            if (simonInputIndex >= simonSequence.size()) {
                charge = simonRound * 20;
                updateStatus();
                setSimonEnabled(false);
                display.setText(
                    "ROOM 1: MEMORY SEQUENCE\n\n" +
                    "Round " + simonRound + " COMPLETE!\n" +
                    "Door charge: " + charge + "%"
                );

                javax.swing.Timer next = new javax.swing.Timer(1200, e -> {
                    ((javax.swing.Timer) e.getSource()).stop();
                    nextSimonRound();
                });
                next.setRepeats(false);
                next.start();
            }
        } else {
            setSimonEnabled(false);
            display.setText(
                "ROOM 1: MEMORY SEQUENCE\n\n" +
                "WRONG! You pressed " + SIMON_NAMES[colorIdx] +
                "\nExpected: " + SIMON_NAMES[simonSequence.get(simonInputIndex)] +
                "\n\nRestarting from round 1..."
            );
            simonSequence.clear();
            simonRound = 0;
            charge = 0;
            updateStatus();

            javax.swing.Timer restart = new javax.swing.Timer(1500, e -> {
                ((javax.swing.Timer) e.getSource()).stop();
                if (challengeActive && !gameOver) nextSimonRound();
            });
            restart.setRepeats(false);
            restart.start();
        }
    }

    private void setSimonEnabled(boolean enabled) {
        if (simonButtons == null) return;
        for (int i = 0; i < simonButtons.length; i++) {
            simonButtons[i].setEnabled(enabled);
        }
    }

    // ==================== ROOM 2: LEVER PUZZLE ====================

    private void startLeverPuzzle() {
        generateLeverPuzzle();
        leverClickIndex = 0;
        showLeverUI();
    }

    private void generateLeverPuzzle() {
        ArrayList<Integer> pool = new ArrayList<>();
        for (int i = 0; i < 4; i++) pool.add(i);

        leverOrder = new int[4];
        for (int i = 0; i < 4; i++) {
            int pick = random.nextInt(pool.size());
            leverOrder[i] = pool.remove(pick);
        }

        leverClues = new String[3];
        leverClues[0] = "The " + LEVER_NAMES[leverOrder[0]] +
                         " lever must be pulled FIRST.";
        leverClues[1] = "The " + LEVER_NAMES[leverOrder[3]] +
                         " lever must be pulled LAST.";
        leverClues[2] = LEVER_NAMES[leverOrder[1]] +
                         " is pulled before " + LEVER_NAMES[leverOrder[2]] + ".";
    }

    private void showLeverUI() {
        buttonPanel.removeAll();

        display.setText(
            "ROOM 2: LEVER PUZZLE\n\n" +
            "Read the clues. Pull the levers in order.\n\n" +
            "CLUES:\n" +
            "  1)  " + leverClues[0] + "\n" +
            "  2)  " + leverClues[1] + "\n" +
            "  3)  " + leverClues[2] + "\n\n" +
            "Pull lever " + (leverClickIndex + 1) + " of 4..."
        );

        JPanel leverPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        leverPanel.setBackground(BG);
        leverPanel.setBorder(BorderFactory.createEmptyBorder(10, 30, 15, 30));

        leverButtons = new JButton[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            leverButtons[i] = new JButton(LEVER_NAMES[i]);
            leverButtons[i].setFont(new Font("Arial", Font.BOLD, 18));
            leverButtons[i].setForeground(Color.WHITE);
            leverButtons[i].setBackground(LEVER_COLORS[i]);
            leverButtons[i].setOpaque(true);
            leverButtons[i].setBorderPainted(false);
            leverButtons[i].setFocusPainted(false);
            leverButtons[i].setCursor(new Cursor(Cursor.HAND_CURSOR));
            leverButtons[i].setPreferredSize(new Dimension(150, 90));
            leverButtons[i].addActionListener(e -> handleLeverClick(idx));
            leverPanel.add(leverButtons[i]);
        }

        buttonPanel.add(leverPanel);
        updateStatus();
        refreshUI();
    }

    private void handleLeverClick(int leverIdx) {
        if (!challengeActive || gameOver) return;

        if (leverIdx == leverOrder[leverClickIndex]) {
            leverButtons[leverIdx].setBackground(SUCCESS);
            leverButtons[leverIdx].setText("✓ " + LEVER_NAMES[leverIdx]);
            leverButtons[leverIdx].setEnabled(false);
            leverClickIndex++;
            charge = leverClickIndex * 25;
            updateStatus();

            if (leverClickIndex >= 4) {
                charge = 100;
                updateStatus();
                completeRoom();
            } else {
                display.setText(
                    "ROOM 2: LEVER PUZZLE\n\n" +
                    "CORRECT!\n\n" +
                    "CLUES:\n" +
                    "  1)  " + leverClues[0] + "\n" +
                    "  2)  " + leverClues[1] + "\n" +
                    "  3)  " + leverClues[2] + "\n\n" +
                    "Pull lever " + (leverClickIndex + 1) + " of 4..."
                );
            }
        } else {
            for (int i = 0; i < leverButtons.length; i++) {
                leverButtons[i].setEnabled(false);
            }

            display.setText(
                "ROOM 2: LEVER PUZZLE\n\n" +
                "WRONG ORDER!\n" +
                "Electric shock!\n\n" +
                "Generating new puzzle..."
            );

            javax.swing.Timer reset = new javax.swing.Timer(1500, e -> {
                ((javax.swing.Timer) e.getSource()).stop();
                if (!challengeActive || gameOver) return;
                leverClickIndex = 0;
                charge = 0;
                generateLeverPuzzle();
                showLeverUI();
            });
            reset.setRepeats(false);
            reset.start();
        }
    }

    // ==================== ROOM 3: LASER GRID ====================

    private void startLaserGrid() {
        dodgeRound = 0;
        suspicion = 0;
        suspicionBar.setVisible(true);
        updateStatus();
        nextLaserRound();
    }

    private void nextLaserRound() {
        if (gameOver || !challengeActive) return;

        dodgeRound++;
        if (dodgeRound > 5) {
            charge = 100;
            updateStatus();
            completeRoom();
            return;
        }

        currentPlayer = 1;

        // Place 2 random lasers on a 6-tile grid
        laserTiles = new boolean[6];
        int placed = 0;
        while (placed < 2) {
            int pos = random.nextInt(6);
            if (!laserTiles[pos]) {
                laserTiles[pos] = true;
                placed++;
            }
        }

        display.setText(
            "ROOM 3: LASER GRID\n\n" +
            "Round " + dodgeRound + " of 5\n" +
            "Suspicion: " + suspicion + "%\n\n" +
            "MEMORIZE THE RED TILES! They are lasers!"
        );

        showLaserGrid(true);

        // Hide lasers after a brief window (gets shorter each round)
        int showTime = Math.max(800, 2200 - (dodgeRound * 280));
        stopAnimTimer();
        animTimer = new javax.swing.Timer(showTime, e -> {
            ((javax.swing.Timer) e.getSource()).stop();
            animTimer = null;
            if (!challengeActive || gameOver) return;
            showLaserGrid(false);
            display.setText(
                "ROOM 3: LASER GRID\n\n" +
                "Round " + dodgeRound + " of 5\n" +
                "Suspicion: " + suspicion + "%\n\n" +
                "ROBOT ALPHA: Click a SAFE tile!"
            );
        });
        animTimer.setRepeats(false);
        animTimer.start();
    }

    private void showLaserGrid(boolean showLasers) {
        buttonPanel.removeAll();

        JPanel grid = new JPanel(new GridLayout(2, 3, 12, 12));
        grid.setBackground(BG);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 50, 12, 50));

        Color tileColor = new Color(50, 60, 90);
        gridButtons = new JButton[6];

        for (int i = 0; i < 6; i++) {
            final int idx = i;
            gridButtons[i] = new JButton("TILE " + (i + 1));
            gridButtons[i].setFont(new Font("Arial", Font.BOLD, 14));
            gridButtons[i].setForeground(Color.WHITE);
            gridButtons[i].setOpaque(true);
            gridButtons[i].setBorderPainted(false);
            gridButtons[i].setFocusPainted(false);
            gridButtons[i].setCursor(new Cursor(Cursor.HAND_CURSOR));
            gridButtons[i].setPreferredSize(new Dimension(120, 70));

            if (showLasers && laserTiles[i]) {
                gridButtons[i].setBackground(DANGER);
                gridButtons[i].setText("LASER");
                gridButtons[i].setEnabled(false);
            } else {
                gridButtons[i].setBackground(tileColor);
                gridButtons[i].setEnabled(!showLasers);
            }

            gridButtons[i].addActionListener(e -> handleGridClick(idx));
            grid.add(gridButtons[i]);
        }

        buttonPanel.add(grid);
        refreshUI();
    }

    private void handleGridClick(int tileIdx) {
        if (!challengeActive || gameOver) return;

        String who = currentPlayer == 1 ? "ALPHA" : "BETA";

        if (laserTiles[tileIdx]) {
            gridButtons[tileIdx].setBackground(DANGER);
            gridButtons[tileIdx].setText("LASER!");
            suspicion += 20;
            suspicion = Math.min(100, suspicion);
            updateStatus();
            display.append("\n" + who + " hit a LASER! Suspicion +20%");

            if (suspicion >= 100) {
                for (int i = 0; i < gridButtons.length; i++) {
                    gridButtons[i].setEnabled(false);
                }
                display.append("\n\nSUSPICION METER FULL!");

                javax.swing.Timer fail = new javax.swing.Timer(1200, e -> {
                    ((javax.swing.Timer) e.getSource()).stop();
                    restartRoom("SUSPICION REACHED 100%!");
                });
                fail.setRepeats(false);
                fail.start();
                return;
            }
        } else {
            gridButtons[tileIdx].setBackground(SUCCESS);
            gridButtons[tileIdx].setText("SAFE");
            display.append("\n" + who + " is SAFE!");
        }

        gridButtons[tileIdx].setEnabled(false);

        if (currentPlayer == 1) {
            currentPlayer = 2;
            updateStatus();
            display.append("\n\nROBOT BETA: Click a SAFE tile!");
        } else {
            // Both players done, disable remaining tiles
            for (int i = 0; i < gridButtons.length; i++) {
                gridButtons[i].setEnabled(false);
            }
            charge = dodgeRound * 20;
            updateStatus();

            javax.swing.Timer next = new javax.swing.Timer(1200, e -> {
                ((javax.swing.Timer) e.getSource()).stop();
                nextLaserRound();
            });
            next.setRepeats(false);
            next.start();
        }
    }

    // ==================== ROOM COMPLETION ====================

    private void completeRoom() {
        if (gameOver || currentRoom == null || currentRoom.isCompleted()) return;
        challengeActive = false;
        stopAnimTimer();
        currentRoom.complete();

        int stars = currentRoom.calculateStars();
        int digit = generateCodeDigit(roomIndex);
        codeDigits[roomIndex] = digit;

        Robot scorer = (roomIndex % 2 == 0) ? player1 : player2;
        scorer.addStars(stars);
        scorer.setCodeDigit(digit);
        totalStars += stars;

        roomLabel.setForeground(SUCCESS);
        updateStatus();
        buttonPanel.removeAll();

        display.setText(
            "ROOM " + (roomIndex + 1) + " COMPLETE!\n\n" +
            "Door unlocked!\n\n" +
            "Time remaining: " + currentRoom.getTimeRemaining() + " seconds\n" +
            "Stars earned:   " + currentRoom.starDisplay(stars) +
            "  (" + stars + "/3)\n\n" +
            "CODE DIGIT COLLECTED:  " + digit + "\n\n" +
            "(Remember this digit!)"
        );

        if (roomIndex < 2) {
            addButton("WALK THROUGH DOOR", SUCCESS, e -> {
                if (gameOver) return;
                roomIndex++;
                showTransition();
            });
        } else {
            addButton("PROCEED TO FINAL EXIT", SUCCESS, e -> finalExit());
        }
        refreshUI();
    }

    private void showTransition() {
        buttonPanel.removeAll();
        roomLabel.setText("");

        String[] stories = {
            "The door groans open...\n\n" +
            "Emergency lights flicker in a dark corridor.\n" +
            "Steam hisses from cracked pipes overhead.\n" +
            "You hear machinery grinding in the distance.\n\n" +
            "Another locked door waits at the end of\n" +
            "the hallway.\n\n" +
            "Code digits collected so far: " + roomIndex + "/3",

            "Steam fills the corridor as you push\n" +
            "through the second door...\n\n" +
            "The factory rumbles beneath your feet.\n" +
            "Red warning lights pulse along the walls.\n" +
            "You can see the final exit ahead.\n\n" +
            "One more room stands between you\n" +
            "and freedom.\n\n" +
            "Code digits collected so far: " + roomIndex + "/3"
        };

        display.setText(stories[roomIndex - 1]);
        addButton("CONTINUE", ACCENT, e -> startRoom());
        refreshUI();
    }

    private int generateCodeDigit(int index) {
        boolean used;
        int digit;
        do {
            digit = random.nextInt(10);
            used = false;
            for (int i = 0; i < index; i++) {
                if (codeDigits[i] == digit) {
                    used = true;
                }
            }
        } while (used);
        return digit;
    }

    private void restartRoom(String reason) {
        if (gameOver || currentRoom == null || currentRoom.isCompleted()) return;
        challengeActive = false;
        stopAnimTimer();
        buttonPanel.removeAll();

        display.setText(
            "=== SYSTEM FAILURE ===\n\n" +
            reason + "\n\n" +
            "All progress in this room has been reset.\n" +
            "Previous rooms remain completed.\n\n" +
            "You must try again."
        );

        currentRoom.reset();
        charge = 0;
        suspicion = 0;
        updateStatus();
        addButton("RESTART ROOM", WARNING, e -> startRoom());
        refreshUI();
    }

    // ==================== FINAL EXIT ====================

    private void finalExit() {
        if (gameOver || roomIndex != 2 || !currentRoom.isCompleted()) return;
        challengeActive = false;
        suspicionBar.setVisible(false);
        buttonPanel.removeAll();
        roomLabel.setText("FINAL EXIT");
        roomLabel.setForeground(WARNING);

        display.setText(
            "======= FINAL EXIT TERMINAL =======\n\n" +
            "All three rooms completed!\n\n" +
            "You collected three code digits during\n" +
            "your escape. Enter them in the order\n" +
            "you collected them to open the final door.\n\n" +
            "Attempts remaining: " + attempts + "\n\n" +
            "Enter the 3-digit code below:"
        );

        codeInput = new JTextField(8);
        codeInput.setFont(new Font("Arial", Font.BOLD, 24));
        codeInput.setHorizontalAlignment(JTextField.CENTER);
        codeInput.setBackground(PANEL_BG);
        codeInput.setForeground(Color.WHITE);
        codeInput.setCaretColor(Color.WHITE);
        codeInput.setBorder(BorderFactory.createLineBorder(ACCENT, 2));
        buttonPanel.add(codeInput);
        addButton("UNLOCK EXIT", SUCCESS, e -> verifyCode());
        refreshUI();
    }

    private void verifyCode() {
        if (gameOver) return;
        String entered = codeInput.getText().trim();

        if (entered.length() != 3) {
            display.append("\n\nEnter exactly 3 digits (0-9).");
            codeInput.setText("");
            return;
        }
        boolean valid = true;
        for (int i = 0; i < entered.length(); i++) {
            char c = entered.charAt(i);
            if (c < '0' || c > '9') {
                valid = false;
            }
        }
        if (!valid) {
            display.append("\n\nEnter only digits (0-9).");
            codeInput.setText("");
            return;
        }

        String correct = "" + codeDigits[0] + codeDigits[1] + codeDigits[2];

        if (entered.equals(correct)) {
            endGame(true);
        } else {
            attempts--;
            int cmp = entered.compareTo(correct);
            String hint = cmp < 0 ? "too low" : "too high";
            display.append("\n\nINCORRECT! (Code is numerically " + hint + ")");
            display.append("\nAttempts remaining: " + attempts);
            codeInput.setText("");

            if (attempts <= 0) {
                endGame(false);
            }
        }
    }

    // ==================== END GAME ====================

    private void endGame(boolean won) {
        if (gameOver) return;
        gameOver = true;
        challengeActive = false;
        stopAnimTimer();
        if (gameTimer != null) gameTimer.stop();

        buttonPanel.removeAll();
        suspicionBar.setVisible(false);

        if (won) {
            roomLabel.setText("ESCAPE SUCCESSFUL");
            roomLabel.setForeground(SUCCESS);

            int mins = totalTime / 60;
            int secs = totalTime % 60;
            display.setText(
                "=================================\n" +
                "       ESCAPE SUCCESSFUL!\n" +
                "=================================\n\n" +
                "The final exit has opened!\n" +
                "Both robots escaped the factory!\n\n" +
                "Scrapping procedure CANCELLED.\n\n" +
                "FINAL RESULTS:\n" +
                "  Rooms completed:  3/3\n" +
                "  Total stars:      " + totalStars + "/9\n" +
                "  Time remaining:   " + mins + ":" +
                    String.format("%02d", secs) + "\n" +
                "  ALPHA stars:      " + player1.getStars() + "\n" +
                "  BETA  stars:      " + player2.getStars() + "\n\n" +
                "CONGRATULATIONS!"
            );
        } else {
            roomLabel.setText("MISSION FAILED");
            roomLabel.setForeground(DANGER);

            int completed = 0;
            for (int i = 0; i < rooms.length; i++) {
                if (rooms[i].isCompleted()) completed++;
            }

            display.setText(
                "=================================\n" +
                "          GAME OVER\n" +
                "=================================\n\n" +
                "The factory clock has reached midnight\n" +
                "or all exit attempts were used.\n\n" +
                "The escape mission has failed.\n\n" +
                "RESULTS:\n" +
                "  Rooms completed:  " + completed + "/3\n" +
                "  Total stars:      " + totalStars + "/9\n\n" +
                "MISSION TERMINATED."
            );
        }

        addButton("PLAY AGAIN", ACCENT, e -> {
            dispose();
            new RobotEscapeGame();
        });
        refreshUI();
    }

    // ==================== UTILITIES ====================

    private void stopAnimTimer() {
        if (animTimer != null) {
            animTimer.stop();
            animTimer = null;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RobotEscapeGame());
    }
}
