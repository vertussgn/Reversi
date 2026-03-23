package com.reversi;

import java.util.List;

/**
 * ReversiGameAdapter – Híd a meglévő játéklogika és az UI között.
 *
 * A UI KIZÁRÓLAG ezen az adapteren keresztül kommunikál a játékkal.
 * A meglévő ReversiState és MinimaxAI osztályokat NEM módosítja.
 *
 * Megvalósított API (amelyet a ReversiUI használ):
 *   - getBoard()           → aktuális táblaállapot másolata
 *   - getCurrentPlayer()   → aktuális játékos (1=fekete/ember, 2=fehér/AI)
 *   - getScore()           → int[2]: [fekete korongok, fehér korongok]
 *   - getValidMoves()      → érvényes lépések listája
 *   - makeMove(row, col)   → emberi lépés + AI válasz
 *   - reset()              → új játék indítása
 *   - isGameOver()         → véget ért-e a játék
 *   - getWinner()          → győztes (0=döntetlen, 1=fekete, 2=fehér)
 *   - isAiThinking()       → AI gondolkodik-e éppen
 */
class ReversiGameAdapter {

    // =========================================================
    // Belső állapot – csak a meglévő osztályokat használja
    // =========================================================

    private ReversiState allapot;
    private MinimaxAI    ai;
    private final int    aiMelyseg;
    private boolean      aiGondolkodik;
    private boolean      jatekVege;

    // =========================================================
    // Konstruktor
    // =========================================================

    /**
     * @param aiMelyseg Minimax keresési mélység (ajánlott: 4-6)
     */
    public ReversiGameAdapter(int aiMelyseg) {
        this.aiMelyseg    = aiMelyseg;
        this.aiGondolkodik = false;
        this.jatekVege    = false;
        this.allapot      = new ReversiState();
        this.ai           = new MinimaxAI(aiMelyseg, true); // alfa-béta metszéssel
    }

    // =========================================================
    // UI API
    // =========================================================

    /**
     * Visszaadja a tábla mély másolatát (az UI nem módosíthatja közvetlenül).
     * @return 8×8-as int tömb (0=üres, 1=fekete, 2=fehér)
     */
    public int[][] getBoard() {
        int[][] masolat = new int[ReversiState.MERET][ReversiState.MERET];
        for (int i = 0; i < ReversiState.MERET; i++) {
            System.arraycopy(allapot.tabla[i], 0, masolat[i], 0, ReversiState.MERET);
        }
        return masolat;
    }

    /**
     * Az éppen következő játékos azonosítója.
     * @return 1 = fekete (ember), 2 = fehér (AI)
     */
    public int getCurrentPlayer() {
        return allapot.aktualisJatekos;
    }

    /**
     * Aktuális pontszám.
     * @return int[]{feketeKorong, fehérKorong}
     */
    public int[] getScore() {
        return new int[]{
                allapot.korongokSzama(ReversiState.FEKETE),
                allapot.korongokSzama(ReversiState.FEHER)
        };
    }

    /**
     * Az aktuális játékos érvényes lépéseinek listája.
     * @return Lista [sor, oszlop] párokból (0-indexelt)
     */
    public List<int[]> getValidMoves() {
        return allapot.getValidMoves();
    }

    /**
     * Végrehajtja az emberi játékos lépését, majd ha érvényes volt,
     * az AI azonnal válaszol (szinkron, háttérszálon hívandó a UI-ból).
     *
     * Lépési folyamat:
     *   1. Ember lép (sor, oszlop)
     *   2. Ha nincs érvényes lépése az AI-nak → AI kimarad
     *   3. AI (MinimaxAI) kiszámolja és végrehajtja a legjobb lépést
     *   4. Ha nincs érvényes lépése az embernek → ember kimarad (AI lép újra)
     *
     * @param sor    0-indexelt sor
     * @param oszlop 0-indexelt oszlop
     * @return true, ha az emberi lépés érvényes volt
     */
    public boolean makeMove(int sor, int oszlop) {
        if (jatekVege || aiGondolkodik) return false;
        if (allapot.aktualisJatekos != ReversiState.FEKETE) return false;

        // Emberi lépés
        boolean sikeres = allapot.makeMove(sor, oszlop);
        if (!sikeres) return false;

        // Játék vége ellenőrzés
        if (allapot.isGameOver()) {
            jatekVege = true;
            return true;
        }

        // AI köre – kimaradás kezelésével
        aiGondolkodik = true;
        futtasdAiKort();
        aiGondolkodik = false;

        // Játék vége (AI lépés után)
        if (allapot.isGameOver()) {
            jatekVege = true;
        }

        return true;
    }

    /**
     * Új játékot indít – visszaállítja a kezdőállapotot.
     */
    public void reset() {
        allapot       = new ReversiState();
        ai            = new MinimaxAI(aiMelyseg, true);
        aiGondolkodik = false;
        jatekVege     = false;
    }

    /** Véget ért-e a játék? */
    public boolean isGameOver() {
        return jatekVege || allapot.isGameOver();
    }

    /**
     * Visszaadja a győztest.
     * @return 1=fekete (ember), 2=fehér (AI), 0=döntetlen
     */
    public int getWinner() {
        return allapot.getGyoztes();
    }

    /** Az AI éppen gondolkodik-e? (UI letiltáshoz hasznos) */
    public boolean isAiThinking() {
        return aiGondolkodik;
    }

    // =========================================================
    // Belső segéd: AI kör végrehajtása kimaradás-kezeléssel
    // =========================================================

    private void futtasdAiKort() {
        // Az AI addig lép (kimaradás esetén az ember), amíg az AI sorra kerül
        // és tud lépni, vagy a játék véget ér.
        int biztositekSzamlalo = 0; // végtelen ciklus ellen

        while (!allapot.isGameOver() && biztositekSzamlalo < 4) {
            biztositekSzamlalo++;

            if (allapot.aktualisJatekos == ReversiState.FEHER) {
                // AI lép
                if (!allapot.vanLepese(ReversiState.FEHER)) {
                    // AI-nak nincs lépése → kimarad, ember jön
                    allapot.aktualisJatekos = ReversiState.FEKETE;
                    break; // visszaadjuk a vezérlést az embernek
                }
                int[] aiLepes = ai.legjobbLepes(allapot);
                if (aiLepes != null) {
                    allapot.makeMove(aiLepes[0], aiLepes[1]);
                }
                break; // AI lépett, ember következik

            } else {
                // Ember sora van, de az emberi lépés már megtörtént – ez nem fordulhat elő
                // normál esetben. Ha mégis ide jutunk (pl. mindkét félnek volt kimaradása),
                // kilépünk és visszaadjuk a vezérlést.
                if (!allapot.vanLepese(ReversiState.FEKETE)) {
                    // Embernek sincs lépése → AI lép újra
                    allapot.aktualisJatekos = ReversiState.FEHER;
                } else {
                    break; // ember tud lépni, visszaadjuk
                }
            }
        }
    }
}