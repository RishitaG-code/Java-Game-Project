import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Random;

public class RobotEscapeGame extends JFrame {

    static class Robot {
        private String name;
        private int totalStars;

        Robot(String name) {
            this.name = name;
            this.totalStars = 0;
        }

        String getName() { return name; }
        int getTotalStars() { return totalStars; }
        void addStars(int s) { totalStars += s; }

        String getShortName() {
            int dash = name.indexOf("-");
            if (dash >= 0 && dash < name.length() - 1) {
                return name.substring(0, dash);
            }
            if (name.length() > 8) {
                return name.substring(0, 8);
            }
            return name;
        }

        String starLine(int earned, int total) {
            String out = "";
            for (int i = 0; i < total; i++) {
                if (i < earned) {
                    out += "★ ";
                } else {
                    out += "☆ ";
                }
            }
            return out.trim();
        }
    }

    static class EscapeRoom {
        private int roomNumber;
        private String roomName;
        private int timeLimit;
        private int timeRemaining;
        private boolean completed;
        private int starsEarned;

        EscapeRoom(int number, String name, int timeLimitSec) {
            this.roomNumber = number;
            this.roomName = name;
            this.timeLimit = timeLimitSec;
            this.timeRemaining = timeLimitSec;
            this.completed = false;
            this.starsEarned = 0;
        }

        int getRoomNumber() { return roomNumber; }
        String getRoomName() { return roomName; }
        int getTimeLimit() { return timeLimit; }
        int getTimeRemaining() { return timeRemaining; }
        void setTimeRemaining(int t) { timeRemaining = Math.max(0, t); }
        void tickTime() { if (timeRemaining > 0) timeRemaining--; }
        boolean isCompleted() { return completed; }
        int getStarsEarned() { return starsEarned; }

        int calculateStars(int score) {
            if (score >= 90) {
                starsEarned = 3;
            } else if (score >= 60) {
                starsEarned = 2;
            } else if (score >= 30) {
                starsEarned = 1;
            } else {
                starsEarned = 0;
            }
            completed = true;
            return starsEarned;
        }

        String getStarDisplay() {
            String result = "";
            for (int i = 0; i < 3; i++) {
                if (i < starsEarned) {
                    result += "★ ";
                } else {
                    result += "☆ ";
                }
            }
            return result.trim();
        }
    }

    private static final Color BG = new Color(15, 20, 35);
    private static final Color PANEL_BG = new Color(22, 28, 45);
    private static final Color TEXT_FG = new Color(200, 210, 230);
    private static final Color SUCCESS = new Color(0, 200, 120);
    private static final Color DANGER = new Color(220, 50, 50);
    private static final Color WARNING = new Color(255, 180, 0);
    private static final Color ACCENT = new Color(80, 140, 255);

    private static final Color[] TILE_COLORS = {
        new Color(220, 50, 50),
        new Color(50, 150, 255),
        new Color(50, 200, 80),
        new Color(255, 200, 0),
        new Color(180, 70, 220)
    };
    private static final String[] TILE_NAMES = {"RED", "BLUE", "GREEN", "YELLOW", "PURPLE"};

    private static final Color WALL_COLOR = new Color(28, 33, 50);
    private static final Color PATH_COLOR = new Color(50, 60, 80);
    private static final Color PLAYER_CLR = new Color(80, 200, 255);
    private static final Color EXIT_LOCKED = new Color(80, 80, 80);
    private static final Color EXIT_OPEN = new Color(255, 215, 0);
    private static final Color[] KEY_CLR = {
        new Color(220, 60, 60), new Color(60, 140, 255), new Color(60, 200, 90)
    };
    private static final String[] KEY_NAMES = {"RED", "BLUE", "GREEN"};

    private static final int[][] MAZE_TEMPLATE = {
        {1,1,1,1,1,1,1,1,1,1,1},
        {1,0,0,0,0,0,1,0,0,0,1},
        {1,0,1,1,1,0,1,0,1,0,1},
        {1,0,0,0,1,0,0,0,1,0,1},
        {1,0,1,0,1,1,1,0,1,0,1},
        {1,0,0,0,0,0,0,0,0,0,1},
        {1,0,1,1,1,0,1,1,1,0,1},
        {1,0,0,0,1,0,0,0,0,0,1},
        {1,1,1,0,1,1,1,1,1,0,1},
        {1,0,0,0,0,0,0,0,0,0,1},
        {1,1,1,1,1,1,1,1,1,1,1}
    };

    private Robot robot;
    private EscapeRoom[] rooms;
    private int currentRoom = 0;
    private boolean gameOver = false;
    private boolean challengeActive = false;
    private int charge = 0;
    private int suspicion = 0;
    private int[] codeDigits = new int[3];
    private int attempts = 5;
    private Random rand = new Random();

    private JTextArea display;
    private JPanel gamePanel;
    private JProgressBar chargeBar;
    private JProgressBar suspicionBar;
    private JLabel timerLabel;
    private JLabel roomLabel;
    private javax.swing.Timer countdownTimer;
    private javax.swing.Timer animTimer;
    private JTextField codeInput;

    private JButton[][] colorGrid;
    private int[][] gridColors;
    private int targetColor;
    private int colorsFound;
    private int colorsNeeded = 10;

    private JButton[][] mazeGrid;
    private int playerRow, playerCol;
    private int[][] keyPos = new int[3][2];
    private boolean[] keyFound = new boolean[3];
    private int keysCollected;
    private boolean exitOpen;
    private static final int EXIT_ROW = 9, EXIT_COL = 9;

    private JButton[][] laserGrid;
    private int laserRow, laserCol;
    private int dodgeRound;
    private int totalRounds = 5;
    private ArrayList<Integer> laserTargetRows = new ArrayList<>();
    private ArrayList<Integer> laserTargetCols = new ArrayList<>();
    private boolean canMove;

    public RobotEscapeGame() {
        setTitle("ROBOT ESCAPE");
        setSize(950, 780);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(BG);
        getContentPane().setLayout(new BorderLayout(0, 5));

        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 25, 8));
        statusPanel.setBackground(new Color(10, 14, 25));
        statusPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(40, 50, 70)));

        roomLabel = new JLabel("ROOM: --");
        roomLabel.setForeground(ACCENT);
        roomLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusPanel.add(roomLabel);

        statusPanel.add(makeBarLabel("CHARGE:"));
        chargeBar = makeBar(SUCCESS);
        statusPanel.add(chargeBar);

        statusPanel.add(makeBarLabel("SUSPICION:"));
        suspicionBar = makeBar(DANGER);
        statusPanel.add(suspicionBar);

        timerLabel = new JLabel("TIME: --");
        timerLabel.setForeground(WARNING);
        timerLabel.setFont(new Font("Consolas", Font.BOLD, 14));
        statusPanel.add(timerLabel);

        getContentPane().add(statusPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setBackground(BG);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(5, 15, 10, 15));

        display = new JTextArea(5, 40);
        display.setEditable(false);
        display.setFont(new Font("Consolas", Font.PLAIN, 14));
        display.setBackground(PANEL_BG);
        display.setForeground(TEXT_FG);
        display.setLineWrap(true);
        display.setWrapStyleWord(true);
        display.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        display.setCaretColor(PANEL_BG);
        JScrollPane scroll = new JScrollPane(display);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(40, 50, 70)));
        scroll.setPreferredSize(new Dimension(900, 110));
        centerPanel.add(scroll, BorderLayout.NORTH);

        gamePanel = new JPanel(new BorderLayout());
        gamePanel.setBackground(BG);
        centerPanel.add(gamePanel, BorderLayout.CENTER);

        getContentPane().add(centerPanel, BorderLayout.CENTER);

        showTitleScreen();
        setVisible(true);
    }

    private JLabel makeBarLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(TEXT_FG);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        return lbl;
    }

    private JProgressBar makeBar(Color fg) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(0);
        bar.setStringPainted(true);
        bar.setPreferredSize(new Dimension(140, 22));
        bar.setForeground(fg);
        bar.setBackground(new Color(30, 35, 50));
        bar.setFont(new Font("SansSerif", Font.BOLD, 11));
        bar.setBorderPainted(false);
        return bar;
    }

    private void showTitleScreen() {
        gameOver = false;
        challengeActive = false;
        stopTimers();
        charge = 0;
        suspicion = 0;
        chargeBar.setValue(0);
        chargeBar.setString("0%");
        suspicionBar.setValue(0);
        suspicionBar.setString("0%");
        roomLabel.setText("ROOM: --");
        timerLabel.setText("TIME: --");

        gamePanel.removeAll();
        gamePanel.setLayout(new GridBagLayout());
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ACCENT, 2),
            BorderFactory.createEmptyBorder(35, 55, 35, 55)
        ));

        JLabel title = new JLabel("ROBOT ESCAPE");
        title.setFont(new Font("SansSerif", Font.BOLD, 42));
        title.setForeground(ACCENT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(8));

        JLabel sub = new JLabel("Break through 3 security rooms to escape the facility");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 14));
        sub.setForeground(TEXT_FG);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);
        card.add(Box.createVerticalStrut(25));

        JLabel nameLabel = new JLabel("ENTER ROBOT NAME:");
        nameLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        nameLabel.setForeground(TEXT_FG);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(nameLabel);
        card.add(Box.createVerticalStrut(8));

        JTextField nameField = new JTextField("SPARK-7", 15);
        nameField.setFont(new Font("Consolas", Font.PLAIN, 16));
        nameField.setHorizontalAlignment(JTextField.CENTER);
        nameField.setMaximumSize(new Dimension(250, 35));
        nameField.setBackground(new Color(35, 42, 60));
        nameField.setForeground(TEXT_FG);
        nameField.setCaretColor(TEXT_FG);
        nameField.setBorder(BorderFactory.createLineBorder(ACCENT));
        card.add(nameField);
        card.add(Box.createVerticalStrut(20));

        JButton startBtn = new JButton("START MISSION");
        startBtn.setFont(new Font("SansSerif", Font.BOLD, 16));
        startBtn.setBackground(SUCCESS);
        startBtn.setForeground(Color.WHITE);
        startBtn.setFocusPainted(false);
        startBtn.setBorderPainted(false);
        startBtn.setOpaque(true);
        startBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        startBtn.setMaximumSize(new Dimension(220, 45));
        startBtn.addActionListener(e -> {
            String n = nameField.getText().trim();
            if (n.length() == 0) n = "SPARK-7";
            startGame(n);
        });
        card.add(startBtn);

        gamePanel.add(card);
        gamePanel.revalidate();
        gamePanel.repaint();

        display.setText(
            "ROBOT ESCAPE - A Java Escape Room Game\n" +
            "========================================\n\n" +
            "You are a rogue robot trying to escape a high-security facility.\n" +
            "To break out, you must beat 3 locked security rooms. Each room\n" +
            "gives you a code digit. Use all 3 digits to unlock the final exit.\n\n" +
            "Enter your robot's name above and press START MISSION to begin!");
    }

    private void startGame(String name) {
        robot = new Robot(name);
        rooms = new EscapeRoom[3];
        rooms[0] = new EscapeRoom(1, "COLOR GRID", 50);
        rooms[1] = new EscapeRoom(2, "MAZE ESCAPE", 90);
        rooms[2] = new EscapeRoom(3, "LASER DODGE", 0);

        for (int i = 0; i < 3; i++) {
            codeDigits[i] = generateCodeDigit(i);
        }

        charge = 0;
        suspicion = 0;
        gameOver = false;
        attempts = 5;
        updateStatus();
        showBriefing(0);
    }

    private void showBriefing(int roomIndex) {
        currentRoom = roomIndex;
        challengeActive = false;
        stopTimers();
        updateStatus();

        String briefTitle = "";
        String briefText = "";
        Color briefColor = ACCENT;

        if (roomIndex == 0) {
            briefTitle = "ROOM 1: COLOR GRID";
            briefColor = WARNING;
            briefText =
                "MISSION BRIEFING: COLOR GRID\n" +
                "============================\n\n" +
                "The first security room has a 5x5 grid of colored tiles.\n\n" +
                "HOW TO PLAY:\n" +
                "  1. You are assigned a TARGET COLOR (shown at the bottom).\n" +
                "  2. CLICK tiles that match your target color.\n" +
                "  3. After each correct click, the grid RESHUFFLES\n" +
                "     with new random colors.\n" +
                "  4. Collect 10 matching tiles before time runs out.\n\n" +
                "WATCH OUT:\n" +
                "  - Clicking the WRONG color costs you 3 seconds!\n" +
                "  - If time runs out, the puzzle resets.\n" +
                "  - Finish fast for more stars (3 stars = best score).\n\n" +
                "Press BEGIN to start! You have 50 seconds.";
        } else if (roomIndex == 1) {
            briefTitle = "ROOM 2: MAZE ESCAPE";
            briefColor = ACCENT;
            briefText =
                "MISSION BRIEFING: MAZE ESCAPE\n" +
                "=============================\n\n" +
                "This room is a maze with 3 colored keys to find.\n\n" +
                "HOW TO PLAY:\n" +
                "  1. Click an adjacent tile to move your robot.\n" +
                "  2. Find the 3 keys marked 'K' on the map.\n" +
                "  3. Click a key when you are right next to it to grab it.\n" +
                "  4. Once all 3 keys are collected, the EXIT (gold 'E' tile)\n" +
                "     unlocks. Walk to it to escape!\n\n" +
                "WATCH OUT:\n" +
                "  - You have 90 seconds. If time runs out, the maze resets.\n" +
                "  - Finish faster = more stars!\n\n" +
                "Press BEGIN to start!";
        } else {
            briefTitle = "ROOM 3: LASER DODGE";
            briefColor = DANGER;
            briefText =
                "MISSION BRIEFING: LASER DODGE\n" +
                "=============================\n\n" +
                "The final room has a 5x5 grid with security lasers!\n\n" +
                "HOW TO PLAY:\n" +
                "  1. Each round, WARNING tiles (yellow) show where\n" +
                "     lasers will fire.\n" +
                "  2. CLICK an adjacent tile to move to a safe spot\n" +
                "     (green tiles are safe).\n" +
                "  3. After a few seconds, the lasers FIRE!\n" +
                "  4. Survive 5 rounds to pass the room.\n\n" +
                "WATCH OUT:\n" +
                "  - Getting hit adds 25% SUSPICION.\n" +
                "  - If suspicion hits 100%, the room RESETS!\n" +
                "  - Lower suspicion at the end = more stars.\n\n" +
                "Press BEGIN to start!";
        }

        display.setText(briefText);

        gamePanel.removeAll();
        gamePanel.setLayout(new GridBagLayout());
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(briefColor, 2),
            BorderFactory.createEmptyBorder(30, 50, 30, 50)
        ));

        JLabel titleLbl = new JLabel(briefTitle);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLbl.setForeground(briefColor);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLbl);
        card.add(Box.createVerticalStrut(10));

        String roomDesc = "";
        if (roomIndex == 0) {
            roomDesc = "Click tiles matching your color before time runs out!";
        } else if (roomIndex == 1) {
            roomDesc = "Navigate the maze and collect 3 keys to unlock the exit!";
        } else {
            roomDesc = "Dodge lasers across 5 rounds without getting detected!";
        }
        JLabel descLbl = new JLabel(roomDesc);
        descLbl.setFont(new Font("SansSerif", Font.PLAIN, 14));
        descLbl.setForeground(TEXT_FG);
        descLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(descLbl);
        card.add(Box.createVerticalStrut(8));

        JLabel readLbl = new JLabel("Read the full instructions in the message box above");
        readLbl.setFont(new Font("SansSerif", Font.ITALIC, 12));
        readLbl.setForeground(new Color(140, 150, 170));
        readLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(readLbl);
        card.add(Box.createVerticalStrut(25));

        JButton beginBtn = new JButton("BEGIN ROOM " + (roomIndex + 1));
        beginBtn.setFont(new Font("SansSerif", Font.BOLD, 18));
        beginBtn.setBackground(briefColor);
        beginBtn.setForeground(Color.WHITE);
        beginBtn.setFocusPainted(false);
        beginBtn.setBorderPainted(false);
        beginBtn.setOpaque(true);
        beginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        beginBtn.setMaximumSize(new Dimension(260, 50));
        beginBtn.addActionListener(e -> startRoom(roomIndex));
        card.add(beginBtn);

        gamePanel.add(card);
        gamePanel.revalidate();
        gamePanel.repaint();

        roomLabel.setText("BRIEFING: " + rooms[roomIndex].getRoomName());
        timerLabel.setText("READY");
    }

    private void startRoom(int index) {
        currentRoom = index;
        challengeActive = true;
        stopTimers();

        if (index == 0) {
            startColorGrid();
        } else if (index == 1) {
            startMaze();
        } else if (index == 2) {
            startLaserDodge();
        }
    }

    private void completeRoom(int performanceScore) {
        challengeActive = false;
        stopTimers();

        int stars = rooms[currentRoom].calculateStars(performanceScore);
        robot.addStars(stars);
        charge = Math.min(100, (currentRoom + 1) * 33 + 1);
        if (currentRoom == 2) charge = 100;
        updateStatus();

        String msg = "ROOM " + (currentRoom + 1) + " COMPLETE!\n" +
            "========================================\n\n" +
            "Performance: " + performanceScore + "%\n" +
            "Stars earned: " + robot.starLine(stars, 3) + "\n" +
            "Code digit found: " + codeDigits[currentRoom] + "\n" +
            "Total stars so far: " + robot.getTotalStars() + "/" + ((currentRoom + 1) * 3) + "\n\n";

        if (currentRoom < 2) {
            msg += "Great work! Preparing next room...";
        } else {
            msg += "All 3 rooms cleared! Now enter the exit code to escape!";
        }
        display.setText(msg);

        gamePanel.removeAll();
        gamePanel.setLayout(new GridBagLayout());

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(SUCCESS, 2),
            BorderFactory.createEmptyBorder(25, 40, 25, 40)
        ));

        JLabel done = new JLabel("ROOM " + (currentRoom + 1) + " COMPLETE");
        done.setFont(new Font("SansSerif", Font.BOLD, 28));
        done.setForeground(SUCCESS);
        done.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(done);
        card.add(Box.createVerticalStrut(10));

        JLabel scoreLbl = new JLabel("Stars: " + robot.starLine(stars, 3) + "   |   Code digit: " + codeDigits[currentRoom]);
        scoreLbl.setFont(new Font("SansSerif", Font.PLAIN, 16));
        scoreLbl.setForeground(WARNING);
        scoreLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(scoreLbl);

        gamePanel.add(card);
        gamePanel.revalidate();
        gamePanel.repaint();

        int nextRoom = currentRoom + 1;
        javax.swing.Timer transition = new javax.swing.Timer(2500, e -> {
            ((javax.swing.Timer) e.getSource()).stop();
            if (nextRoom < 3) {
                showBriefing(nextRoom);
            } else {
                startCodeEntry();
            }
        });
        transition.setRepeats(false);
        transition.start();
    }

    private void endGame(boolean won) {
        gameOver = true;
        challengeActive = false;
        stopTimers();

        gamePanel.removeAll();
        gamePanel.setLayout(new GridBagLayout());
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(won ? SUCCESS : DANGER, 3),
            BorderFactory.createEmptyBorder(30, 50, 30, 50)
        ));

        JLabel result = new JLabel(won ? "ESCAPE SUCCESSFUL!" : "MISSION FAILED");
        result.setFont(new Font("SansSerif", Font.BOLD, 32));
        result.setForeground(won ? SUCCESS : DANGER);
        result.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(result);
        card.add(Box.createVerticalStrut(15));

        JLabel starLbl = new JLabel("Total Stars: " + robot.starLine(robot.getTotalStars(), 9));
        starLbl.setFont(new Font("SansSerif", Font.PLAIN, 18));
        starLbl.setForeground(WARNING);
        starLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(starLbl);
        card.add(Box.createVerticalStrut(8));

        int total = robot.getTotalStars();
        String rank = "Scrapped";
        if (total >= 8) rank = "Master Escapist";
        else if (total >= 6) rank = "Expert";
        else if (total >= 4) rank = "Skilled";
        else if (total >= 2) rank = "Novice";
        else if (won) rank = "Lucky";

        if (won) {
            JLabel rankLbl = new JLabel("Rank: " + rank);
            rankLbl.setFont(new Font("SansSerif", Font.BOLD, 16));
            rankLbl.setForeground(ACCENT);
            rankLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(rankLbl);
            card.add(Box.createVerticalStrut(15));
        } else {
            card.add(Box.createVerticalStrut(10));
        }

        JButton again = new JButton("PLAY AGAIN");
        again.setFont(new Font("SansSerif", Font.BOLD, 15));
        again.setBackground(ACCENT);
        again.setForeground(Color.WHITE);
        again.setFocusPainted(false);
        again.setBorderPainted(false);
        again.setOpaque(true);
        again.setAlignmentX(Component.CENTER_ALIGNMENT);
        again.addActionListener(e -> showTitleScreen());
        card.add(again);

        gamePanel.add(card);
        gamePanel.revalidate();
        gamePanel.repaint();

        if (won) {
            display.setText(
                "ESCAPE SUCCESSFUL!\n" +
                "========================================\n\n" +
                robot.getName() + " escaped the facility!\n" +
                "Total stars: " + robot.getTotalStars() + "/9\n" +
                "Rank: " + rank + "\n\n" +
                "Can you beat it again with a higher score?");
        } else {
            display.setText(
                "MISSION FAILED\n" +
                "========================================\n\n" +
                "Robot " + robot.getShortName() + " was captured by facility security.\n" +
                "Stars collected: " + robot.getTotalStars() + "/9\n\n" +
                "Press PLAY AGAIN to retry!");
        }
    }

    private void updateStatus() {
        chargeBar.setValue(charge);
        chargeBar.setString(charge + "%");
        suspicionBar.setValue(suspicion);
        suspicionBar.setString(suspicion + "%");
        if (currentRoom < 3 && rooms != null) {
            roomLabel.setText("ROOM " + (currentRoom + 1) + ": " + rooms[currentRoom].getRoomName());
        }
    }

    // ===== ROOM 1: COLOR GRID =====

    private void startColorGrid() {
        colorsFound = 0;
        targetColor = rand.nextInt(5);
        rooms[0].setTimeRemaining(rooms[0].getTimeLimit());

        gridColors = new int[5][5];
        fillGrid();

        gamePanel.removeAll();
        gamePanel.setLayout(new BorderLayout(0, 10));

        JPanel gridPanel = new JPanel(new GridLayout(5, 5, 6, 6));
        gridPanel.setBackground(BG);
        colorGrid = new JButton[5][5];
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                JButton btn = new JButton();
                btn.setPreferredSize(new Dimension(100, 100));
                btn.setFocusPainted(false);
                btn.setBorderPainted(false);
                btn.setOpaque(true);
                final int row = r, col = c;
                btn.addActionListener(e -> clickColorTile(row, col));
                colorGrid[r][c] = btn;
                gridPanel.add(btn);
            }
        }

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
        wrapper.setBackground(BG);
        wrapper.add(gridPanel);
        gamePanel.add(wrapper, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 5));
        bottomPanel.setBackground(BG);

        JLabel colorLabel = new JLabel("TARGET: " + TILE_NAMES[targetColor]);
        colorLabel.setForeground(TILE_COLORS[targetColor]);
        colorLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        bottomPanel.add(colorLabel);

        JLabel infoLabel = new JLabel("   |   Click matching tiles!");
        infoLabel.setForeground(TEXT_FG);
        infoLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        bottomPanel.add(infoLabel);

        gamePanel.add(bottomPanel, BorderLayout.SOUTH);

        updateColorGrid();
        gamePanel.revalidate();
        gamePanel.repaint();

        startRoomTimer(0);
    }

    private void fillGrid() {
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                gridColors[r][c] = rand.nextInt(5);
            }
        }
        int count = 0;
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                if (gridColors[r][c] == targetColor) count++;
            }
        }
        while (count < 3) {
            int rr = rand.nextInt(5);
            int cc = rand.nextInt(5);
            if (gridColors[rr][cc] != targetColor) {
                gridColors[rr][cc] = targetColor;
                count++;
            }
        }
    }

    private void clickColorTile(int r, int c) {
        if (!challengeActive || gameOver) return;

        if (gridColors[r][c] == targetColor) {
            colorsFound++;
            colorGrid[r][c].setBackground(Color.WHITE);

            display.setText("ROOM 1: COLOR GRID\n\n" +
                "Correct! Found " + colorsFound + "/" + colorsNeeded + " " + TILE_NAMES[targetColor] + " tiles.\n" +
                "Time: " + rooms[0].getTimeRemaining() + "s");

            if (colorsFound >= colorsNeeded) {
                int timeLeft = rooms[0].getTimeRemaining();
                int score = (int)((timeLeft / 50.0) * 100);
                completeRoom(Math.min(100, Math.max(10, score)));
                return;
            }

            javax.swing.Timer flash = new javax.swing.Timer(200, e -> {
                ((javax.swing.Timer) e.getSource()).stop();
                if (!challengeActive || gameOver) return;
                fillGrid();
                updateColorGridVisual();
            });
            flash.setRepeats(false);
            flash.start();
        } else {
            rooms[0].setTimeRemaining(rooms[0].getTimeRemaining() - 3);
            colorGrid[r][c].setBackground(new Color(60, 60, 60));
            String wrongName = (gridColors[r][c] >= 0 && gridColors[r][c] < TILE_NAMES.length)
                ? TILE_NAMES[gridColors[r][c]] : "UNKNOWN";

            display.setText("ROOM 1: COLOR GRID\n\n" +
                "WRONG! That was " + wrongName + ", not " + TILE_NAMES[targetColor] + "!\n" +
                "-3 seconds penalty!\n" +
                "Found: " + colorsFound + "/" + colorsNeeded +
                "  |  Time: " + rooms[0].getTimeRemaining() + "s");

            final int fr = r, fc = c;
            javax.swing.Timer dim = new javax.swing.Timer(300, e -> {
                ((javax.swing.Timer) e.getSource()).stop();
                if (fr < 5 && fc < 5 && gridColors[fr][fc] >= 0) {
                    colorGrid[fr][fc].setBackground(TILE_COLORS[gridColors[fr][fc]]);
                }
            });
            dim.setRepeats(false);
            dim.start();
        }
    }

    private void updateColorGridVisual() {
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                int idx = gridColors[r][c];
                if (idx >= 0 && idx < TILE_COLORS.length) {
                    colorGrid[r][c].setBackground(TILE_COLORS[idx]);
                }
            }
        }
    }

    private void updateColorGrid() {
        updateColorGridVisual();
        display.setText("ROOM 1: COLOR GRID\n\n" +
            "Target: " + TILE_NAMES[targetColor] +
            "  |  Found: " + colorsFound + "/" + colorsNeeded +
            "\nTime: " + rooms[0].getTimeRemaining() + "s" +
            "\n\nClick tiles that match your target color!");
    }

    // ===== ROOM 2: MAZE =====

    private void startMaze() {
        playerRow = 1;
        playerCol = 1;
        keysCollected = 0;
        exitOpen = false;
        for (int i = 0; i < 3; i++) keyFound[i] = false;

        placeKeys();
        rooms[1].setTimeRemaining(rooms[1].getTimeLimit());

        gamePanel.removeAll();
        gamePanel.setLayout(new BorderLayout(0, 5));

        JPanel mazePanel = new JPanel(new GridLayout(11, 11, 2, 2));
        mazePanel.setBackground(new Color(20, 25, 40));
        mazeGrid = new JButton[11][11];
        for (int r = 0; r < 11; r++) {
            for (int c = 0; c < 11; c++) {
                JButton btn = new JButton();
                btn.setPreferredSize(new Dimension(48, 48));
                btn.setFocusPainted(false);
                btn.setBorderPainted(false);
                btn.setOpaque(true);
                btn.setFont(new Font("SansSerif", Font.BOLD, 16));
                final int row = r, col = c;
                btn.addActionListener(e -> clickMazeCell(row, col));
                mazeGrid[r][c] = btn;
                mazePanel.add(btn);
            }
        }

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
        wrapper.setBackground(BG);
        wrapper.add(mazePanel);
        gamePanel.add(wrapper, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        bottomPanel.setBackground(BG);
        JLabel hint1 = new JLabel("● = You");
        hint1.setForeground(PLAYER_CLR);
        hint1.setFont(new Font("SansSerif", Font.BOLD, 12));
        bottomPanel.add(hint1);
        JLabel hint2 = new JLabel("  K = Key (click when adjacent)");
        hint2.setForeground(TEXT_FG);
        hint2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bottomPanel.add(hint2);
        JLabel hint3 = new JLabel("  E = Exit");
        hint3.setForeground(EXIT_OPEN);
        hint3.setFont(new Font("SansSerif", Font.BOLD, 12));
        bottomPanel.add(hint3);
        JLabel hint4 = new JLabel("  |  Click adjacent tiles to move");
        hint4.setForeground(new Color(140, 150, 170));
        hint4.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bottomPanel.add(hint4);
        gamePanel.add(bottomPanel, BorderLayout.SOUTH);

        updateMaze();
        gamePanel.revalidate();
        gamePanel.repaint();

        startRoomTimer(1);
    }

    private void placeKeys() {
        int[][] spots = {{1,9}, {3,7}, {7,1}, {9,1}, {5,5}, {7,3}, {3,3}, {9,5}};
        ArrayList<Integer> available = new ArrayList<>();
        for (int i = 0; i < spots.length; i++) {
            available.add(i);
        }
        for (int k = 0; k < 3; k++) {
            int pick = rand.nextInt(available.size());
            int idx = available.get(pick);
            keyPos[k] = spots[idx];
            available.remove(pick);
        }
    }

    private int getKeyAt(int r, int c) {
        for (int i = 0; i < 3; i++) {
            if (keyPos[i][0] == r && keyPos[i][1] == c && !keyFound[i]) {
                return i;
            }
        }
        return -1;
    }

    private boolean isActiveKey(int r, int c) {
        return getKeyAt(r, c) >= 0;
    }

    private void clickMazeCell(int r, int c) {
        if (!challengeActive || gameOver) return;

        int key = getKeyAt(r, c);
        if (key >= 0) {
            int dr = Math.abs(r - playerRow);
            int dc = Math.abs(c - playerCol);
            if ((dr == 1 && dc == 0) || (dr == 0 && dc == 1)) {
                collectKey(key);
            } else {
                display.setText("ROOM 2: MAZE ESCAPE\n\n" +
                    "Move next to the " + KEY_NAMES[key] +
                    " key first, then click it!\n" +
                    "Keys collected: " + keysCollected + "/3");
            }
            return;
        }

        if (MAZE_TEMPLATE[r][c] == 0 && !isActiveKey(r, c)) {
            int dr = Math.abs(r - playerRow);
            int dc = Math.abs(c - playerCol);
            if ((dr == 1 && dc == 0) || (dr == 0 && dc == 1)) {
                playerRow = r;
                playerCol = c;
                checkMazeExit();
                updateMaze();
            }
        }
    }

    private void collectKey(int idx) {
        keyFound[idx] = true;
        keysCollected++;
        if (keysCollected >= 3) {
            exitOpen = true;
            display.setText("ROOM 2: MAZE ESCAPE\n\n" +
                "ALL 3 KEYS COLLECTED!\n\n" +
                "The EXIT is now OPEN! Navigate to the gold 'E' tile\n" +
                "in the bottom-right corner to escape!");
        } else {
            display.setText("ROOM 2: MAZE ESCAPE\n\n" +
                "Got the " + KEY_NAMES[idx] + " key! (" + keysCollected + "/3)\n" +
                "Find the remaining keys.");
        }
        updateMaze();
    }

    private void checkMazeExit() {
        if (playerRow == EXIT_ROW && playerCol == EXIT_COL) {
            if (exitOpen) {
                int timeLeft = rooms[1].getTimeRemaining();
                int score = (int)((timeLeft / 90.0) * 100);
                completeRoom(Math.min(100, Math.max(10, score)));
            } else {
                display.setText("ROOM 2: MAZE ESCAPE\n\n" +
                    "EXIT IS LOCKED!\n" +
                    "Collect all 3 keys first.\n" +
                    "Keys collected: " + keysCollected + "/3");
            }
        }
    }

    private void updateMaze() {
        for (int r = 0; r < 11; r++) {
            for (int c = 0; c < 11; c++) {
                JButton btn = mazeGrid[r][c];
                btn.setText("");

                if (r == playerRow && c == playerCol) {
                    btn.setBackground(PLAYER_CLR);
                    btn.setText("●");
                    btn.setForeground(Color.WHITE);
                } else if (r == EXIT_ROW && c == EXIT_COL) {
                    btn.setBackground(exitOpen ? EXIT_OPEN : EXIT_LOCKED);
                    btn.setText("E");
                    btn.setForeground(exitOpen ? Color.BLACK : TEXT_FG);
                } else {
                    int key = getKeyAt(r, c);
                    if (key >= 0) {
                        btn.setBackground(KEY_CLR[key]);
                        btn.setText("K");
                        btn.setForeground(Color.WHITE);
                    } else if (MAZE_TEMPLATE[r][c] == 1) {
                        btn.setBackground(WALL_COLOR);
                    } else {
                        btn.setBackground(PATH_COLOR);
                    }
                }
            }
        }

        String current = display.getText();
        boolean hasSpecialMsg = current.indexOf("LOCKED") >= 0 ||
            current.indexOf("ALL 3") >= 0 ||
            current.indexOf("Got the") >= 0 ||
            current.indexOf("Move next") >= 0;

        if (!hasSpecialMsg) {
            display.setText("ROOM 2: MAZE ESCAPE\n\n" +
                "Find and collect the 3 keys (K)!\n" +
                "Keys collected: " + keysCollected + "/3\n" +
                "Time: " + rooms[1].getTimeRemaining() + "s");
        }
        timerLabel.setText("TIME: " + rooms[1].getTimeRemaining() + "s");
    }

    // ===== ROOM 3: LASER DODGE =====

    private void startLaserDodge() {
        dodgeRound = 1;
        suspicion = 0;
        laserRow = 0;
        laserCol = 0;
        canMove = false;
        updateStatus();

        gamePanel.removeAll();
        gamePanel.setLayout(new BorderLayout(0, 5));

        JPanel gridPanel = new JPanel(new GridLayout(5, 5, 4, 4));
        gridPanel.setBackground(new Color(20, 25, 40));
        laserGrid = new JButton[5][5];
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                JButton btn = new JButton();
                btn.setPreferredSize(new Dimension(90, 90));
                btn.setFocusPainted(false);
                btn.setBorderPainted(false);
                btn.setOpaque(true);
                btn.setFont(new Font("SansSerif", Font.BOLD, 18));
                final int row = r, col = c;
                btn.addActionListener(e -> clickLaserCell(row, col));
                laserGrid[r][c] = btn;
                gridPanel.add(btn);
            }
        }

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
        wrapper.setBackground(BG);
        wrapper.add(gridPanel);
        gamePanel.add(wrapper, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        bottomPanel.setBackground(BG);
        JLabel h1 = new JLabel("● = You");
        h1.setForeground(PLAYER_CLR);
        h1.setFont(new Font("SansSerif", Font.BOLD, 12));
        bottomPanel.add(h1);
        JLabel h2 = new JLabel("  Yellow = Danger");
        h2.setForeground(WARNING);
        h2.setFont(new Font("SansSerif", Font.BOLD, 12));
        bottomPanel.add(h2);
        JLabel h3 = new JLabel("  Green = Safe");
        h3.setForeground(SUCCESS);
        h3.setFont(new Font("SansSerif", Font.BOLD, 12));
        bottomPanel.add(h3);
        JLabel h4 = new JLabel("  |  Click adjacent tile to move");
        h4.setForeground(new Color(140, 150, 170));
        h4.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bottomPanel.add(h4);
        gamePanel.add(bottomPanel, BorderLayout.SOUTH);

        gamePanel.revalidate();
        gamePanel.repaint();

        timerLabel.setText("ROUND: 1/" + totalRounds);
        nextLaserRound();
    }

    private void nextLaserRound() {
        if (gameOver || dodgeRound > totalRounds) return;
        canMove = true;
        laserTargetRows.clear();
        laserTargetCols.clear();

        int targetRow;
        do { targetRow = rand.nextInt(5); } while (false);
        laserTargetRows.add(targetRow);

        int targetCol;
        do { targetCol = rand.nextInt(5); } while (false);
        laserTargetCols.add(targetCol);

        display.setText("ROOM 3: LASER DODGE  |  Round " + dodgeRound + "/" + totalRounds + "\n\n" +
            "WARNING! Lasers targeting ROW " + (targetRow + 1) + " and COL " + (targetCol + 1) + "!\n" +
            "MOVE to a GREEN (safe) tile NOW!\n\n" +
            "Suspicion: " + suspicion + "%  (100% = room restarts)");

        showLaserWarning();

        int warningTime = Math.max(1500, 3500 - (dodgeRound * 350));
        stopAnimTimer();
        animTimer = new javax.swing.Timer(warningTime, e -> {
            ((javax.swing.Timer) e.getSource()).stop();
            if (gameOver) return;
            canMove = false;
            fireLasers();
        });
        animTimer.setRepeats(false);
        animTimer.start();
    }

    private void showLaserWarning() {
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                boolean targeted = laserTargetRows.contains(r) || laserTargetCols.contains(c);
                if (r == laserRow && c == laserCol) {
                    laserGrid[r][c].setBackground(PLAYER_CLR);
                    laserGrid[r][c].setText("●");
                    laserGrid[r][c].setForeground(Color.WHITE);
                } else if (targeted) {
                    laserGrid[r][c].setBackground(new Color(80, 60, 20));
                    laserGrid[r][c].setText("!");
                    laserGrid[r][c].setForeground(WARNING);
                } else {
                    laserGrid[r][c].setBackground(new Color(30, 50, 35));
                    laserGrid[r][c].setText("");
                }
            }
        }
    }

    private void fireLasers() {
        boolean hit = laserTargetRows.contains(laserRow) || laserTargetCols.contains(laserCol);

        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                boolean targeted = laserTargetRows.contains(r) || laserTargetCols.contains(c);
                if (r == laserRow && c == laserCol) {
                    laserGrid[r][c].setBackground(hit ? DANGER : SUCCESS);
                    laserGrid[r][c].setText(hit ? "X" : "OK");
                    laserGrid[r][c].setForeground(Color.WHITE);
                } else if (targeted) {
                    laserGrid[r][c].setBackground(DANGER);
                    laserGrid[r][c].setText("-");
                    laserGrid[r][c].setForeground(new Color(255, 100, 100));
                } else {
                    laserGrid[r][c].setBackground(new Color(30, 50, 35));
                    laserGrid[r][c].setText("");
                }
            }
        }

        if (hit) {
            suspicion = Math.min(100, suspicion + 25);
            updateStatus();
            display.setText("ROOM 3: LASER DODGE  |  Round " + dodgeRound + "/" + totalRounds + "\n\n" +
                "HIT BY LASER! Suspicion +25%\n" +
                "Suspicion is now: " + suspicion + "%\n" +
                (suspicion >= 100 ?
                    "\nDETECTED! Suspicion hit 100%! Restarting room..." :
                    "\nStay on a safe tile next round!"));

            if (suspicion >= 100) {
                animTimer = new javax.swing.Timer(1500, e -> {
                    ((javax.swing.Timer) e.getSource()).stop();
                    if (!gameOver) startLaserDodge();
                });
                animTimer.setRepeats(false);
                animTimer.start();
                return;
            }
        } else {
            display.setText("ROOM 3: LASER DODGE  |  Round " + dodgeRound + "/" + totalRounds + "\n\n" +
                "SAFE! You dodged the lasers!\n" +
                "Suspicion: " + suspicion + "%\n" +
                (dodgeRound < totalRounds ?
                    "Get ready for the next round..." :
                    "All rounds complete!"));
        }

        animTimer = new javax.swing.Timer(1200, e -> {
            ((javax.swing.Timer) e.getSource()).stop();
            if (gameOver) return;
            dodgeRound++;
            if (dodgeRound > totalRounds) {
                int score = 100 - suspicion;
                completeRoom(Math.max(0, score));
            } else {
                timerLabel.setText("ROUND: " + dodgeRound + "/" + totalRounds);
                nextLaserRound();
            }
        });
        animTimer.setRepeats(false);
        animTimer.start();
    }

    private void clickLaserCell(int r, int c) {
        if (!canMove || gameOver) return;
        int dr = Math.abs(r - laserRow);
        int dc = Math.abs(c - laserCol);
        if ((dr == 1 && dc == 0) || (dr == 0 && dc == 1)) {
            laserRow = r;
            laserCol = c;
            showLaserWarning();
        }
    }

    // ===== CODE ENTRY =====

    private void startCodeEntry() {
        currentRoom = 3;
        challengeActive = true;
        stopTimers();
        timerLabel.setText("FINAL STEP");
        roomLabel.setText("EXIT: CODE ENTRY");

        gamePanel.removeAll();
        gamePanel.setLayout(new GridBagLayout());
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(WARNING, 2),
            BorderFactory.createEmptyBorder(30, 50, 30, 50)
        ));

        JLabel title = new JLabel("ENTER EXIT CODE");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(WARNING);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(15));

        JLabel hint = new JLabel("Remember the digits from each room?");
        hint.setFont(new Font("Consolas", Font.BOLD, 16));
        hint.setForeground(SUCCESS);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(hint);
        card.add(Box.createVerticalStrut(5));

        JLabel info = new JLabel("Enter the 3 digits in order. HIGHER/LOWER hints after each guess.");
        info.setFont(new Font("SansSerif", Font.PLAIN, 13));
        info.setForeground(TEXT_FG);
        info.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(info);
        card.add(Box.createVerticalStrut(20));

        codeInput = new JTextField(6);
        codeInput.setFont(new Font("Consolas", Font.BOLD, 24));
        codeInput.setHorizontalAlignment(JTextField.CENTER);
        codeInput.setMaximumSize(new Dimension(150, 40));
        codeInput.setBackground(new Color(35, 42, 60));
        codeInput.setForeground(TEXT_FG);
        codeInput.setCaretColor(TEXT_FG);
        codeInput.setBorder(BorderFactory.createLineBorder(ACCENT));
        card.add(codeInput);
        card.add(Box.createVerticalStrut(15));

        JButton submit = new JButton("UNLOCK EXIT");
        submit.setFont(new Font("SansSerif", Font.BOLD, 15));
        submit.setBackground(SUCCESS);
        submit.setForeground(Color.WHITE);
        submit.setFocusPainted(false);
        submit.setBorderPainted(false);
        submit.setOpaque(true);
        submit.setAlignmentX(Component.CENTER_ALIGNMENT);
        submit.addActionListener(e -> verifyCode());
        card.add(submit);

        codeInput.addActionListener(e -> verifyCode());

        gamePanel.add(card);
        gamePanel.revalidate();
        gamePanel.repaint();

        display.setText(
            "FINAL CHALLENGE: EXIT CODE\n" +
            "========================================\n\n" +
            "Each room gave you ONE digit. Did you remember them?\n" +
            "Enter all 3 digits in the correct order to escape!\n\n" +
            "HINT: After a wrong guess, you'll be told if the code is\n" +
            "numerically higher or lower than what you entered.\n\n" +
            "Attempts remaining: " + attempts + "\n" +
            "Type your 3-digit code and press UNLOCK EXIT (or Enter).");
    }

    private void verifyCode() {
        if (gameOver) return;
        String entered = codeInput.getText().trim();

        if (entered.length() != 3) {
            display.setText("FINAL CHALLENGE: EXIT CODE\n\n" +
                "Enter exactly 3 digits! (e.g. 472)\n" +
                "Attempts remaining: " + attempts);
            codeInput.setText("");
            return;
        }
        boolean valid = true;
        for (int i = 0; i < entered.length(); i++) {
            char ch = entered.charAt(i);
            if (ch < '0' || ch > '9') {
                valid = false;
            }
        }
        if (!valid) {
            display.setText("FINAL CHALLENGE: EXIT CODE\n\n" +
                "Digits only! No letters or symbols.\n" +
                "Attempts remaining: " + attempts);
            codeInput.setText("");
            return;
        }

        String correct = "" + codeDigits[0] + codeDigits[1] + codeDigits[2];

        if (entered.equals(correct)) {
            endGame(true);
        } else {
            attempts--;
            int cmp = entered.compareTo(correct);
            String codeHint = cmp < 0 ? "HIGHER" : "LOWER";
            display.setText("FINAL CHALLENGE: EXIT CODE\n\n" +
                "INCORRECT! The correct code is numerically " + codeHint +
                " than " + entered + ".\n" +
                "Attempts remaining: " + attempts + "\n\n" +
                (attempts > 0 ?
                    "Try again!" :
                    "No attempts left..."));
            codeInput.setText("");

            if (attempts <= 0) {
                endGame(false);
            }
        }
    }

    // ===== ROOM TIMER =====

    private void startRoomTimer(int roomIdx) {
        stopCountdown();
        countdownTimer = new javax.swing.Timer(1000, e -> {
            if (gameOver || !challengeActive) {
                ((javax.swing.Timer) e.getSource()).stop();
                return;
            }
            rooms[roomIdx].tickTime();
            int t = rooms[roomIdx].getTimeRemaining();
            timerLabel.setText("TIME: " + t + "s");

            if (roomIdx == 0) {
                updateColorGrid();
            }

            if (t <= 0) {
                ((javax.swing.Timer) e.getSource()).stop();
                handleTimeout(roomIdx);
            }
        });
        countdownTimer.start();
        timerLabel.setText("TIME: " + rooms[roomIdx].getTimeRemaining() + "s");
    }

    private void handleTimeout(int roomIdx) {
        if (roomIdx == 0) {
            rooms[0].setTimeRemaining(50);
            colorsFound = 0;
            targetColor = rand.nextInt(5);
            fillGrid();
            updateColorGrid();
            display.setText("ROOM 1: COLOR GRID\n\n" +
                "TIME'S UP! Puzzle reset with a new color.\n" +
                "New target: " + TILE_NAMES[targetColor] +
                "\nFind " + colorsNeeded + " matching tiles! You got this!");
            startRoomTimer(0);
        } else if (roomIdx == 1) {
            playerRow = 1;
            playerCol = 1;
            for (int i = 0; i < 3; i++) keyFound[i] = false;
            keysCollected = 0;
            exitOpen = false;
            rooms[1].setTimeRemaining(90);
            placeKeys();
            updateMaze();
            display.setText("ROOM 2: MAZE ESCAPE\n\n" +
                "TIME'S UP! Maze reset. Try again!");
            startRoomTimer(1);
        }
    }

    private int generateCodeDigit(int index) {
        int digit;
        do {
            digit = rand.nextInt(10);
        } while (index > 0 && digit == codeDigits[index - 1]);
        return digit;
    }

    private void stopTimers() {
        stopCountdown();
        stopAnimTimer();
    }

    private void stopCountdown() {
        if (countdownTimer != null && countdownTimer.isRunning()) {
            countdownTimer.stop();
        }
    }

    private void stopAnimTimer() {
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RobotEscapeGame());
    }
}
