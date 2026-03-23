package com.reversi;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * ReversiUI – Java Swing grafikus felhasználói felület
 *
 * Kizárólag a ReversiGameAdapter-en keresztül kommunikál a játéklogikával.
 * A meglévő ReversiState, MinimaxAI és ReversiGame osztályokat NEM módosítja.
 *
 * Felépítés:
 *   ┌─────────────────────────────────┐
 *   │  Fejléc (cím + körjelző)        │
 *   ├─────────────────────────────────┤
 *   │  8×8 játéktábla (gombrácsban)   │
 *   ├─────────────────────────────────┤
 *   │  Pontszám sáv                   │
 *   ├─────────────────────────────────┤
 *   │  „Új játék" gomb                │
 *   └─────────────────────────────────┘
 */
public class ReversiUI extends JFrame {

    // =========================================================
    // Dizájn konstansok – sötét elegáns téma
    // =========================================================

    private static final Color COL_BG          = new Color(18, 22, 30);       // háttér
    private static final Color COL_BOARD_BG    = new Color(26, 68, 46);       // tábla zöld
    private static final Color COL_BOARD_DARK  = new Color(21, 58, 38);       // sötétebb mező
    private static final Color COL_GRID        = new Color(10, 40, 25);       // rácsvonal
    private static final Color COL_VALID       = new Color(120, 220, 80, 90); // lehetséges lépés
    private static final Color COL_LAST_MOVE   = new Color(255, 220, 60, 60); // utolsó lépés
    private static final Color COL_BLACK_DISC  = new Color(28, 28, 35);       // fekete korong
    private static final Color COL_WHITE_DISC  = new Color(245, 242, 230);    // fehér korong
    private static final Color COL_DISC_SHADOW = new Color(0, 0, 0, 100);     // árnyék
    private static final Color COL_TEXT        = new Color(210, 210, 200);    // felirat
    private static final Color COL_TEXT_DIM    = new Color(120, 120, 110);    // halványabb felirat
    private static final Color COL_ACCENT      = new Color(80, 200, 120);     // kiemelő zöld
    private static final Color COL_BTN_BG      = new Color(40, 55, 45);       // gomb háttér
    private static final Color COL_BTN_HOVER   = new Color(55, 80, 60);       // gomb hover
    private static final Color COL_STATUS_BG   = new Color(22, 28, 38);       // státusz sáv

    private static final int CELL_SIZE    = 72;   // mező mérete pixelben
    private static final int DISC_PADDING = 8;    // korong belső margó
    private static final int BOARD_SIZE   = ReversiState.MERET;

    // =========================================================
    // UI komponensek
    // =========================================================

    private final ReversiGameAdapter game;

    /** A 8×8 mezőgombok tömbje */
    private final CellButton[][] cellButtons = new CellButton[BOARD_SIZE][BOARD_SIZE];

    private JLabel lblCurrentPlayer;
    private JLabel lblBlackScore;
    private JLabel lblWhiteScore;
    private JLabel lblStatus;
    private JButton btnNewGame;

    /** Az utolsó lépés koordinátája (kiemeléshez) */
    private int lastMoveRow = -1;
    private int lastMoveCol = -1;

    // =========================================================
    // Konstruktor
    // =========================================================

    public ReversiUI(ReversiGameAdapter game) {
        this.game = game;
        buildUI();
        refreshBoard();
        setVisible(true);
    }

    // =========================================================
    // UI felépítés
    // =========================================================

    private void buildUI() {
        setTitle("Reversi – Othello  ✦  Minimax AI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(COL_BG);
        setLayout(new BorderLayout(0, 0));

        add(buildHeader(),     BorderLayout.NORTH);
        add(buildBoardPanel(), BorderLayout.CENTER);
        add(buildFooter(),     BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null); // képernyő közepére
    }

    // ---------------------------------------------------------
    // Fejléc
    // ---------------------------------------------------------

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COL_BG);
        header.setBorder(new EmptyBorder(22, 28, 10, 28));

        // Cím
        JLabel title = new JLabel("REVERSI");
        title.setFont(new Font("Georgia", Font.BOLD, 30));
        title.setForeground(COL_ACCENT);

        JLabel subtitle = new JLabel("Othello  ·  Minimax AI");
        subtitle.setFont(new Font("Serif", Font.ITALIC, 13));
        subtitle.setForeground(COL_TEXT_DIM);

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setBackground(COL_BG);
        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(2));
        titlePanel.add(subtitle);

        // Aktuális játékos jelző
        lblCurrentPlayer = new JLabel("● Fekete lép");
        lblCurrentPlayer.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblCurrentPlayer.setForeground(COL_TEXT);
        lblCurrentPlayer.setHorizontalAlignment(SwingConstants.RIGHT);

        header.add(titlePanel,       BorderLayout.WEST);
        header.add(lblCurrentPlayer, BorderLayout.EAST);

        // Vékony elválasztó vonal
        JPanel sep = new JPanel();
        sep.setBackground(COL_GRID);
        sep.setPreferredSize(new Dimension(1, 1));
        header.add(sep, BorderLayout.SOUTH);

        return header;
    }

    // ---------------------------------------------------------
    // Játéktábla panel
    // ---------------------------------------------------------

    private JPanel buildBoardPanel() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(COL_BG);
        wrapper.setBorder(new EmptyBorder(14, 20, 14, 20));

        // Tábla konténer: oszlopszámok + sor jelzők + gombok
        JPanel boardContainer = new JPanel(new BorderLayout(0, 0));
        boardContainer.setBackground(COL_BG);

        // Oszlopjelzők (A–H)
        boardContainer.add(buildColumnLabels(), BorderLayout.NORTH);

        // Sorjelzők + tényleges tábla
        JPanel rowsAndBoard = new JPanel(new BorderLayout(0, 0));
        rowsAndBoard.setBackground(COL_BG);
        rowsAndBoard.add(buildRowLabels(),   BorderLayout.WEST);
        rowsAndBoard.add(buildCellGrid(),    BorderLayout.CENTER);
        boardContainer.add(rowsAndBoard, BorderLayout.CENTER);

        wrapper.add(boardContainer);
        return wrapper;
    }

    private JPanel buildColumnLabels() {
        JPanel panel = new JPanel(new GridLayout(1, BOARD_SIZE + 1));
        panel.setBackground(COL_BG);
        panel.add(new JLabel()); // sarok üres cella
        String[] cols = {"A","B","C","D","E","F","G","H"};
        for (String c : cols) {
            JLabel lbl = new JLabel(c, SwingConstants.CENTER);
            lbl.setFont(new Font("Monospaced", Font.BOLD, 11));
            lbl.setForeground(COL_TEXT_DIM);
            lbl.setPreferredSize(new Dimension(CELL_SIZE, 20));
            panel.add(lbl);
        }
        return panel;
    }

    private JPanel buildRowLabels() {
        JPanel panel = new JPanel(new GridLayout(BOARD_SIZE, 1));
        panel.setBackground(COL_BG);
        for (int i = 1; i <= BOARD_SIZE; i++) {
            JLabel lbl = new JLabel(String.valueOf(i), SwingConstants.CENTER);
            lbl.setFont(new Font("Monospaced", Font.BOLD, 11));
            lbl.setForeground(COL_TEXT_DIM);
            lbl.setPreferredSize(new Dimension(20, CELL_SIZE));
            panel.add(lbl);
        }
        return panel;
    }

    private JPanel buildCellGrid() {
        JPanel grid = new JPanel(new GridLayout(BOARD_SIZE, BOARD_SIZE, 1, 1));
        grid.setBackground(COL_GRID);
        grid.setBorder(new LineBorder(COL_GRID, 1));

        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                final int row = r, col = c;
                CellButton btn = new CellButton(r, c);
                btn.addActionListener(e -> onCellClicked(row, col));
                cellButtons[r][c] = btn;
                grid.add(btn);
            }
        }
        return grid;
    }

    // ---------------------------------------------------------
    // Lábléc (pontszám + gomb)
    // ---------------------------------------------------------

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(COL_STATUS_BG);
        footer.setBorder(new EmptyBorder(10, 20, 14, 20));

        // Pontszám sor
        JPanel scorePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 0));
        scorePanel.setBackground(COL_STATUS_BG);

        lblBlackScore = buildScoreLabel("● Fekete", "0", COL_TEXT);
        lblWhiteScore = buildScoreLabel("○ Fehér (AI)", "0", COL_TEXT);
        lblStatus = new JLabel("Fekete kezd – kattints egy mezőre!");
        lblStatus.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblStatus.setForeground(COL_TEXT_DIM);

        scorePanel.add(lblBlackScore);
        scorePanel.add(makeDivider());
        scorePanel.add(lblWhiteScore);

        // Státusz szöveg
        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
        statusRow.setBackground(COL_STATUS_BG);
        statusRow.add(lblStatus);

        // Új játék gomb
        btnNewGame = new StyledButton("⟳  Új játék");
        btnNewGame.addActionListener(e -> onNewGame());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 6));
        btnRow.setBackground(COL_STATUS_BG);
        btnRow.add(btnNewGame);

        footer.add(scorePanel, BorderLayout.NORTH);
        footer.add(statusRow,  BorderLayout.CENTER);
        footer.add(btnRow,     BorderLayout.SOUTH);
        return footer;
    }

    private JLabel buildScoreLabel(String title, String value, Color color) {
        JLabel lbl = new JLabel("<html><center><span style='font-size:10px;color:#888'>"
                + title + "</span><br><b style='font-size:22px'>" + value + "</b></center></html>",
                SwingConstants.CENTER);
        lbl.setForeground(color);
        lbl.setPreferredSize(new Dimension(140, 50));
        return lbl;
    }

    private JLabel makeDivider() {
        JLabel d = new JLabel("│");
        d.setForeground(COL_TEXT_DIM);
        d.setFont(new Font("SansSerif", Font.PLAIN, 24));
        return d;
    }

    // =========================================================
    // Eseménykezelők
    // =========================================================

    /**
     * Mezőre kattintás: meghívja a game.makeMove(row, col) metódust,
     * majd frissíti a teljes UI-t.
     */
    private void onCellClicked(int row, int col) {
        if (game.isGameOver() || game.isAiThinking()) return;
        if (game.getCurrentPlayer() != ReversiState.FEKETE) return;

        // AI gondolkodik – SwingWorker a UI fagyásának elkerüléséhez
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return game.makeMove(row, col);
            }

            @Override
            protected void done() {
                try {
                    boolean sikeres = get();
                    if (sikeres) {
                        lastMoveRow = row;
                        lastMoveCol = col;
                        refreshBoard();
                        if (game.isGameOver()) {
                            showGameOverDialog();
                        }
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        };

        // Letiltjuk a táblát AI gondolkodás közben
        setBoardEnabled(false);
        setStatusText("AI gondolkodik...");
        worker.execute();
    }

    /**
     * „Új játék" gomb: visszaállítja az állapotot és frissíti az UI-t.
     */
    private void onNewGame() {
        game.reset();
        lastMoveRow = -1;
        lastMoveCol = -1;
        refreshBoard();
        setStatusText("Fekete kezd – kattints egy mezőre!");
    }

    // =========================================================
    // UI frissítés
    // =========================================================

    /**
     * Teljes táblafrissítés: lekéri a game.getBoard(), game.getCurrentPlayer(),
     * game.getScore() értékeket, és minden cellát újrarajzol.
     */
    private void refreshBoard() {
        int[][] board         = game.getBoard();
        int     currentPlayer = game.getCurrentPlayer();
        int[]   score         = game.getScore();

        // Érvényes lépések meghatározása (kiemeléshez)
        boolean[][] validMap = new boolean[BOARD_SIZE][BOARD_SIZE];
        if (!game.isGameOver()) {
            for (int[] lm : game.getValidMoves()) {
                validMap[lm[0]][lm[1]] = true;
            }
        }

        // Cellagombok frissítése
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                CellButton btn = cellButtons[r][c];
                btn.setValue(board[r][c]);
                btn.setValidMove(validMap[r][c]);
                btn.setLastMove(r == lastMoveRow && c == lastMoveCol);
                btn.setEnabled(!game.isGameOver()
                        && board[r][c] == ReversiState.URES
                        && validMap[r][c]
                        && currentPlayer == ReversiState.FEKETE);
                btn.repaint();
            }
        }

        // Pontszám frissítése
        updateScoreLabel(lblBlackScore, "● Fekete", score[0]);
        updateScoreLabel(lblWhiteScore, "○ Fehér (AI)", score[1]);

        // Jelző szöveg
        if (!game.isGameOver()) {
            String playerStr = (currentPlayer == ReversiState.FEKETE)
                    ? "● Fekete (Te)" : "○ Fehér (AI)";
            lblCurrentPlayer.setText(playerStr + " lép");
            lblCurrentPlayer.setForeground(
                    currentPlayer == ReversiState.FEKETE ? COL_TEXT : COL_TEXT_DIM);
            if (currentPlayer == ReversiState.FEKETE) {
                setStatusText("A te köröd – válassz egy jelölt mezőt!");
            }
        } else {
            lblCurrentPlayer.setText("Játék vége");
            lblCurrentPlayer.setForeground(COL_ACCENT);
        }

        setBoardEnabled(!game.isGameOver() && currentPlayer == ReversiState.FEKETE);
    }

    private void updateScoreLabel(JLabel lbl, String title, int value) {
        lbl.setText("<html><center>"
                + "<span style='font-size:10px;color:#888'>" + title + "</span><br>"
                + "<b style='font-size:22px;color:#d2d2c8'>" + value + "</b>"
                + "</center></html>");
    }

    /**
     * setBoardEnabled – Engedélyezi/tiltja az üres cellák kattinthatóságát.
     *
     * FONTOS: Ezt a metódust KIZÁRÓLAG az EDT-n szabad hívni (nem kell
     * invokeLater), mivel a hívói (refreshBoard, onCellClicked) maguk is
     * az EDT-n futnak. A korábbi invokeLater() becsomagolás egy MÁSODIK
     * EDT-feladatot ütemezett, amely a refreshBoard() által már helyesen
     * beállított állapotokat felülírta – ez okozta, hogy érvénytelen
     * mezőkre is lehetett kattintani, és a korongok nem fordultak át.
     */
    private void setBoardEnabled(boolean enabled) {
        // Nincs invokeLater – az EDT-n vagyunk, közvetlenül frissítünk
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                CellButton btn = cellButtons[r][c];
                // Csak üres mezőn van értelme engedélyezni,
                // és csak akkor, ha az érvényes lépések közé tartozik
                btn.setEnabled(enabled
                        && btn.getValue() == ReversiState.URES
                        && btn.isValidMove());
            }
        }
    }

    /**
     * setStatusText – Státuszsor szövegének beállítása.
     *
     * Közvetlenül frissít (nincs invokeLater), mivel minden hívója
     * garantáltan az EDT-n fut (done() callback, onNewGame(), refreshBoard()).
     */
    private void setStatusText(String text) {
        lblStatus.setText(text);
    }

    // =========================================================
    // Játék vége popup
    // =========================================================

    private void showGameOverDialog() {
        int[]  score   = game.getScore();
        int    winner  = game.getWinner();
        String title   = "Játék vége";
        String message;
        Color  msgColor;

        if (winner == ReversiState.FEKETE) {
            message  = "🎉  Gratulálok! Ön nyert!\n\n● Fekete: " + score[0]
                    + "   ○ Fehér: " + score[1];
            msgColor = new Color(100, 220, 100);
        } else if (winner == ReversiState.FEHER) {
            message  = "🤖  Az AI nyert!\n\n● Fekete: " + score[0]
                    + "   ○ Fehér: " + score[1];
            msgColor = new Color(220, 120, 80);
        } else {
            message  = "🤝  Döntetlen!\n\n● Fekete: " + score[0]
                    + "   ○ Fehér: " + score[1];
            msgColor = new Color(200, 200, 100);
        }

        // Saját stílusú dialog
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(COL_STATUS_BG);
        panel.setBorder(new EmptyBorder(20, 32, 20, 32));

        JLabel msgLabel = new JLabel("<html><center>" + message.replace("\n", "<br>") + "</center></html>");
        msgLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        msgLabel.setForeground(msgColor);
        msgLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JButton ujJatekBtn = new StyledButton("⟳  Új játék");
        ujJatekBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnPanel.setBackground(COL_STATUS_BG);
        btnPanel.add(ujJatekBtn);

        panel.add(msgLabel, BorderLayout.CENTER);
        panel.add(btnPanel, BorderLayout.SOUTH);

        JDialog dialog = new JDialog(this, title, true);
        dialog.setUndecorated(true);
        dialog.getContentPane().setBackground(COL_STATUS_BG);
        dialog.getRootPane().setBorder(new LineBorder(COL_ACCENT, 2, true));
        dialog.add(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);

        ujJatekBtn.addActionListener(e -> {
            dialog.dispose();
            onNewGame();
        });

        dialog.setVisible(true);
    }

    // =========================================================
    // Belső osztályok
    // =========================================================

    /**
     * CellButton – Egyedi rajzolású táblamező gomb.
     * Megrajzolja a korongot, az árnyékot és a kiemeléseket.
     */
    /**
     * CellButton – Egyedi rajzolású táblamező gomb.
     *
     * A sor/oszlop indexet a konstruktorban tároljuk el (boardRow, boardCol),
     * így a paintComponent nem kénytelen minden rajzolásnál végigiterálni
     * az összes testvérkomponensen – ami lassú és a layout véglegesítése
     * előtt hibás eredményt adhat (pl. sakktábla-minta felcsúszik).
     */
    private static class CellButton extends JButton {

        private final int boardRow;   // rögzített sor index (0–7)
        private final int boardCol;   // rögzített oszlop index (0–7)
        private int     value;        // 0=üres, 1=fekete, 2=fehér
        private boolean validMove;    // érvényes lépés-e az aktuális játékosnak
        private boolean lastMove;     // ez volt-e az utolsó lerakott korong

        /**
         * @param row Sor index (0–7)
         * @param col Oszlop index (0–7)
         */
        CellButton(int row, int col) {
            this.boardRow = row;
            this.boardCol = col;
            setPreferredSize(new Dimension(CELL_SIZE, CELL_SIZE));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setValue(int v)         { this.value     = v; }
        void setValidMove(boolean b) { this.validMove  = b; }
        void setLastMove(boolean b)  { this.lastMove   = b; }
        int  getValue()              { return value; }
        boolean isValidMove()        { return validMove; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();

            // Mező háttér – sakktáblaszerű váltakozás
            boolean dark = ((getBoardRow() + getBoardCol()) % 2 == 0);
            g2.setColor(dark ? COL_BOARD_DARK : COL_BOARD_BG);
            g2.fillRect(0, 0, w, h);

            // Utolsó lépés kiemelése
            if (lastMove) {
                g2.setColor(COL_LAST_MOVE);
                g2.fillRect(0, 0, w, h);
            }

            // Érvényes lépés jelölő (kis pont)
            if (validMove && value == ReversiState.URES) {
                g2.setColor(COL_VALID);
                g2.fillRect(0, 0, w, h);
                // Pont a közepén
                int dotSize = 12;
                g2.setColor(new Color(100, 200, 60, 160));
                g2.fillOval(w/2 - dotSize/2, h/2 - dotSize/2, dotSize, dotSize);
            }

            // Hover effekt (ha engedélyezett és érvényes lépés)
            if (isEnabled() && getModel().isRollover() && value == ReversiState.URES) {
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillRect(0, 0, w, h);
            }

            // Korong rajzolása
            if (value != ReversiState.URES) {
                int pad = DISC_PADDING;
                int cx = pad, cy = pad;
                int dw = w - 2 * pad, dh = h - 2 * pad;

                // Árnyék
                g2.setColor(COL_DISC_SHADOW);
                g2.fillOval(cx + 3, cy + 4, dw, dh);

                // Korong alap
                Color discColor = (value == ReversiState.FEKETE) ? COL_BLACK_DISC : COL_WHITE_DISC;
                g2.setColor(discColor);
                g2.fillOval(cx, cy, dw, dh);

                // Fényes tükröződés
                GradientPaint shine = (value == ReversiState.FEKETE)
                        ? new GradientPaint(cx, cy, new Color(80, 80, 95, 180),
                        cx, cy + dh/2, new Color(0, 0, 0, 0))
                        : new GradientPaint(cx, cy, new Color(255, 255, 255, 200),
                        cx, cy + dh/2, new Color(255, 255, 255, 0));
                g2.setPaint(shine);
                g2.fillOval(cx + dw/6, cy + dh/8, dw * 2/3, dh / 2);
            }

            g2.dispose();
        }

        // Sor/oszlop visszaadása – a konstruktorban rögzített értékek,
        // így nincs szükség komponens-keresésre rajzoláskor.
        private int getBoardRow() { return boardRow; }
        private int getBoardCol() { return boardCol; }
    }

    /**
     * StyledButton – Egységesen formázott gomb.
     */
    private static class StyledButton extends JButton {

        StyledButton(String text) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(COL_ACCENT);
            setBackground(COL_BTN_BG);
            setBorder(new CompoundBorder(
                    new LineBorder(COL_ACCENT, 1, true),
                    new EmptyBorder(8, 22, 8, 22)
            ));
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setContentAreaFilled(false);
            setOpaque(true);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    setBackground(COL_BTN_HOVER);
                }
                @Override public void mouseExited(MouseEvent e) {
                    setBackground(COL_BTN_BG);
                }
            });
        }
    }

    // =========================================================
    // Betűköz segéd (Java 8 kompatibilis workaround)
    // =========================================================

    /** A JLabel alapból nem támogatja a letter-spacing-t – ezt manuálisan kezeljük. */
    private static class SpacedLabel extends JLabel {
        SpacedLabel(String text) { super(text); }
    }

    // =========================================================
    // Main – indítási belépési pont
    // =========================================================

    /**
     * A program futtatható önállóan ebből az osztályból is.
     * Megkérdezi az AI mélységét, majd elindítja a grafikus játékot.
     */
    public static void main(String[] args) {
        // Swing Look & Feel: rendszer natív, vagy Nimbus ha elérhető
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {}

        // AI mélység bekérése dialógusban
        String[] options = {"3 (gyors)", "5 (erős)", "7 (mester)"};
        int choice = JOptionPane.showOptionDialog(
                null,
                "Válaszd ki az AI erősségét (minimax mélység):",
                "Reversi – Indítás",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null, options, options[1]
        );

        int melyseg;
        switch (choice) {
            case 0  -> melyseg = 3;
            case 2  -> melyseg = 7;
            default -> melyseg = 5;
        }

        int finalMelyseg = melyseg;
        SwingUtilities.invokeLater(() -> {
            ReversiGameAdapter adapter = new ReversiGameAdapter(finalMelyseg);
            new ReversiUI(adapter);
        });
    }
}