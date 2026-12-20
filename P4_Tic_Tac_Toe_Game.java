import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class P4_Tic_Tac_Toe_Game extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final int[][] LINES = {
        {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
        {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
        {0, 4, 8}, {2, 4, 6}
    };

    enum Difficulty {
        EASY, MEDIUM, HARD
    }

    static final class GameLogic {
        private GameLogic() {
        }

        static int[] winningLine(char[] board, char mark) {
            for (int[] line : LINES) {
                if (board[line[0]] == mark && board[line[1]] == mark && board[line[2]] == mark) {
                    return line.clone();
                }
            }
            return null;
        }

        static boolean isDraw(char[] board) {
            for (char cell : board) {
                if (cell == ' ') {
                    return false;
                }
            }
            return winningLine(board, 'X') == null && winningLine(board, 'O') == null;
        }

        static List<Integer> emptyCells(char[] board) {
            List<Integer> cells = new ArrayList<>();
            for (int i = 0; i < board.length; i++) {
                if (board[i] == ' ') {
                    cells.add(i);
                }
            }
            return cells;
        }
    }

    static final class AiPlayer {
        private final Random random;

        AiPlayer(Random random) {
            this.random = random;
        }

        int chooseMove(char[] board, Difficulty difficulty) {
            List<Integer> empty = GameLogic.emptyCells(board);
            if (empty.isEmpty()) {
                return -1;
            }
            if (difficulty == Difficulty.EASY) {
                return empty.get(random.nextInt(empty.size()));
            }
            if (difficulty == Difficulty.MEDIUM) {
                int winning = completingMove(board, 'O');
                if (winning >= 0) {
                    return winning;
                }
                int blocking = completingMove(board, 'X');
                if (blocking >= 0) {
                    return blocking;
                }
                return empty.get(random.nextInt(empty.size()));
            }
            int bestScore = Integer.MIN_VALUE;
            int bestMove = empty.get(0);
            for (int move : empty) {
                board[move] = 'O';
                int score = minimax(board, false, 0);
                board[move] = ' ';
                if (score > bestScore) {
                    bestScore = score;
                    bestMove = move;
                }
            }
            return bestMove;
        }

        private int completingMove(char[] board, char mark) {
            for (int move : GameLogic.emptyCells(board)) {
                board[move] = mark;
                boolean wins = GameLogic.winningLine(board, mark) != null;
                board[move] = ' ';
                if (wins) {
                    return move;
                }
            }
            return -1;
        }

        private int minimax(char[] board, boolean aiTurn, int depth) {
            if (GameLogic.winningLine(board, 'O') != null) {
                return 10 - depth;
            }
            if (GameLogic.winningLine(board, 'X') != null) {
                return depth - 10;
            }
            List<Integer> empty = GameLogic.emptyCells(board);
            if (empty.isEmpty()) {
                return 0;
            }
            if (aiTurn) {
                int best = Integer.MIN_VALUE;
                for (int move : empty) {
                    board[move] = 'O';
                    best = Math.max(best, minimax(board, false, depth + 1));
                    board[move] = ' ';
                }
                return best;
            }
            int best = Integer.MAX_VALUE;
            for (int move : empty) {
                board[move] = 'X';
                best = Math.min(best, minimax(board, true, depth + 1));
                board[move] = ' ';
            }
            return best;
        }
    }

    private final JButton[] buttons = new JButton[9];
    private final char[] board = new char[9];
    private final JLabel statusLabel = new JLabel("Player X to move.", SwingConstants.CENTER);
    private final JLabel scoreLabel = new JLabel("Score: X 0 - O 0 - Draws 0", SwingConstants.CENTER);
    private final JComboBox<String> modeBox = new JComboBox<>(new String[] {"Vs AI", "Two Players"});
    private final JComboBox<String> difficultyBox =
        new JComboBox<>(new String[] {"Easy", "Medium", "Hard"});
    private final transient AiPlayer aiPlayer = new AiPlayer(new Random());
    private char currentPlayer = 'X';
    private boolean roundOver;
    private boolean aiThinking;
    private int scoreX;
    private int scoreO;
    private int draws;

    @SuppressWarnings("this-escape")
    public P4_Tic_Tac_Toe_Game() {
        setTitle("Tic-Tac-Toe Game");
        setSize(460, 560);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(buildControls(), BorderLayout.NORTH);
        add(buildBoard(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        difficultyBox.setSelectedItem("Hard");
        modeBox.addActionListener(event -> startRound());
        difficultyBox.addActionListener(event -> startRound());
        startRound();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private JPanel buildControls() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        panel.add(new JLabel("Mode"));
        panel.add(modeBox);
        panel.add(new JLabel("Difficulty"));
        panel.add(difficultyBox);
        JButton restart = new JButton("New round");
        restart.addActionListener(event -> startRound());
        panel.add(restart);
        JButton resetScore = new JButton("Reset score");
        resetScore.addActionListener(event -> {
            scoreX = 0;
            scoreO = 0;
            draws = 0;
            updateScore();
        });
        panel.add(resetScore);
        return panel;
    }

    private JPanel buildBoard() {
        JPanel panel = new JPanel(new GridLayout(3, 3, 6, 6));
        Font font = new Font("Arial", Font.BOLD, 60);
        for (int i = 0; i < buttons.length; i++) {
            final int index = i;
            buttons[i] = new JButton("");
            buttons[i].setFont(font);
            buttons[i].setFocusPainted(false);
            buttons[i].addActionListener(event -> play(index));
            panel.add(buttons[i]);
        }
        return panel;
    }

    private JPanel buildFooter() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 2, 2));
        statusLabel.setFont(new Font("Arial", Font.BOLD, 17));
        scoreLabel.setFont(new Font("Arial", Font.PLAIN, 15));
        panel.add(statusLabel);
        panel.add(scoreLabel);
        return panel;
    }

    private boolean vsAi() {
        return "Vs AI".equals(modeBox.getSelectedItem());
    }

    private Difficulty difficulty() {
        return Difficulty.valueOf(String.valueOf(difficultyBox.getSelectedItem()).toUpperCase());
    }

    private void startRound() {
        for (int i = 0; i < board.length; i++) {
            board[i] = ' ';
            buttons[i].setText("");
            buttons[i].setEnabled(true);
            buttons[i].setBackground(null);
            buttons[i].setForeground(Color.BLACK);
        }
        currentPlayer = 'X';
        roundOver = false;
        aiThinking = false;
        statusLabel.setText("Player X to move.");
        updateScore();
    }

    private void play(int index) {
        if (roundOver || aiThinking || board[index] != ' ') {
            return;
        }
        if (vsAi() && currentPlayer == 'O') {
            return;
        }
        applyMove(index);
        if (!roundOver && vsAi() && currentPlayer == 'O') {
            aiThinking = true;
            statusLabel.setText("AI is thinking.");
            Timer timer = new Timer(350, event -> {
                int move = aiPlayer.chooseMove(board, difficulty());
                aiThinking = false;
                if (move >= 0 && !roundOver) {
                    applyMove(move);
                }
            });
            timer.setRepeats(false);
            timer.start();
        }
    }

    private void applyMove(int index) {
        board[index] = currentPlayer;
        buttons[index].setText(String.valueOf(currentPlayer));
        buttons[index].setForeground(currentPlayer == 'X' ? new Color(0x1F6FEB) : new Color(0xD73A49));
        int[] line = GameLogic.winningLine(board, currentPlayer);
        if (line != null) {
            roundOver = true;
            for (int cell : line) {
                buttons[cell].setBackground(new Color(0xC8F7C5));
                buttons[cell].setForeground(new Color(0x137333));
            }
            if (currentPlayer == 'X') {
                scoreX++;
            } else {
                scoreO++;
            }
            statusLabel.setText("Player " + currentPlayer + " wins.");
            updateScore();
            return;
        }
        if (GameLogic.isDraw(board)) {
            roundOver = true;
            draws++;
            statusLabel.setText("The game is a draw.");
            updateScore();
            return;
        }
        currentPlayer = currentPlayer == 'X' ? 'O' : 'X';
        statusLabel.setText(vsAi() && currentPlayer == 'O'
            ? "AI to move." : "Player " + currentPlayer + " to move.");
    }

    private void updateScore() {
        scoreLabel.setText("Score: X " + scoreX + " - O " + scoreO + " - Draws " + draws);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static int exhaustiveHard(char[] board, AiPlayer ai, int[] outcomes) {
        int[] xLine = GameLogic.winningLine(board, 'X');
        int[] oLine = GameLogic.winningLine(board, 'O');
        if (xLine != null) {
            outcomes[0]++;
            return 1;
        }
        if (oLine != null) {
            outcomes[1]++;
            return 1;
        }
        if (GameLogic.emptyCells(board).isEmpty()) {
            outcomes[2]++;
            return 1;
        }
        int games = 0;
        for (int move : GameLogic.emptyCells(board)) {
            board[move] = 'X';
            if (GameLogic.winningLine(board, 'X') != null
                    || GameLogic.emptyCells(board).isEmpty()) {
                games += exhaustiveHard(board, ai, outcomes);
            } else {
                int aiMove = ai.chooseMove(board, Difficulty.HARD);
                board[aiMove] = 'O';
                games += exhaustiveHard(board, ai, outcomes);
                board[aiMove] = ' ';
            }
            board[move] = ' ';
        }
        return games;
    }

    static void selfTest() {
        char[] row = {'X', 'X', 'X', ' ', 'O', ' ', 'O', ' ', ' '};
        require(GameLogic.winningLine(row, 'X') != null, "row win");
        char[] diagonal = {'O', 'X', 'X', ' ', 'O', ' ', 'X', ' ', 'O'};
        require(GameLogic.winningLine(diagonal, 'O') != null, "diagonal win");
        char[] draw = {'X', 'O', 'X', 'X', 'O', 'O', 'O', 'X', 'X'};
        require(GameLogic.isDraw(draw), "draw detection");
        AiPlayer ai = new AiPlayer(new Random(7));
        char[] winBoard = {'O', 'O', ' ', 'X', 'X', ' ', ' ', ' ', 'X'};
        require(ai.chooseMove(winBoard, Difficulty.MEDIUM) == 2, "medium takes win");
        require(ai.chooseMove(winBoard, Difficulty.HARD) == 2, "hard takes win");
        char[] blockBoard = {'X', 'X', ' ', ' ', 'O', ' ', ' ', ' ', ' '};
        require(ai.chooseMove(blockBoard, Difficulty.MEDIUM) == 2, "medium blocks");
        require(ai.chooseMove(blockBoard, Difficulty.HARD) == 2, "hard blocks");
        char[] empty = {' ', ' ', ' ', ' ', ' ', ' ', ' ', ' ', ' '};
        int easyMove = ai.chooseMove(empty, Difficulty.EASY);
        require(easyMove >= 0 && easyMove < 9, "easy move in range");
        int[] outcomes = new int[3];
        int games = exhaustiveHard(empty.clone(), ai, outcomes);
        require(outcomes[0] == 0, "hard AI never loses");
        System.out.println("P4 selftest passed: hard AI exhaustive games=" + games
            + " aiWins=" + outcomes[1] + " draws=" + outcomes[2] + " humanWins=" + outcomes[0]);
    }

    public static void main(String[] args) {
        if (args.length > 0 && "selftest".equals(args[0])) {
            selfTest();
            return;
        }
        SwingUtilities.invokeLater(P4_Tic_Tac_Toe_Game::new);
    }
}
