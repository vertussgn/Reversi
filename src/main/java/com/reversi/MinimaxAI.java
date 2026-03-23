package com.reversi;

import java.util.List;

/**
 * MinimaxAI – Minimax algoritmus alfa-béta metszéssel
 *
 * Az AI (fehér játékos) legjobbnak ítélt lépését határozza meg
 * a minimax keresési fa bejárásával.
 *
 * Alapfogalmak:
 *   - Maximalizáló játékos: FEHER (AI) → a legnagyobb értéket keresi
 *   - Minimalizáló játékos: FEKETE (ember) → a legkisebb értéket keresi
 *   - Alfa (α): az eddigi legjobb érték, amit a maximalizáló biztosan el tud érni
 *   - Béta (β): az eddigi legjobb érték, amit a minimalizáló biztosan el tud érni
 *   - Ha α ≥ β → metszés, az ág nem vizsgálandó tovább
 *
 * Statisztikák:
 *   - vizsgaltAllapotok: hány csomópontot vizsgált meg a keresés
 *   - alfaBetaMetszes: hány ágat nyírt le az alfa-béta
 */
public class MinimaxAI {

    // =========================================================
    // Beállítások
    // =========================================================

    /** Keresési mélység – minél nagyobb, annál intelligensebb (de lassabb) */
    private int melyseg;

    /** Alfa-béta metszés engedélyezése */
    private boolean alfaBetaEngedelyezve;

    // =========================================================
    // Statisztikák
    // =========================================================

    private int vizsgaltAllapotok;
    private int alfaBetaMetszes;
    private int legjobbErtek;
    private int[] legjobbLepes;

    // =========================================================
    // Konstruktor
    // =========================================================

    /**
     * @param melyseg             Keresési mélység (ajánlott: 4-6)
     * @param alfaBetaEngedelyezve Alfa-béta metszés be/ki
     */
    public MinimaxAI(int melyseg, boolean alfaBetaEngedelyezve) {
        this.melyseg = melyseg;
        this.alfaBetaEngedelyezve = alfaBetaEngedelyezve;
    }

    // =========================================================
    // Legjobb lépés keresése (belépési pont)
    // =========================================================

    /**
     * Meghatározza a fehér AI legjobb lépését minimax kereséssel.
     *
     * @param allapot Az aktuális játékállapot
     * @return A legjobb lépés [sor, oszlop], vagy null ha nincs lépés
     */
    public int[] legjobbLepes(ReversiState allapot) {
        // Statisztikák nullázása
        vizsgaltAllapotok = 0;
        alfaBetaMetszes = 0;
        legjobbErtek = Integer.MIN_VALUE;
        legjobbLepes = null;

        List<int[]> lepesek = allapot.getValidMoves();
        if (lepesek.isEmpty()) return null;

        System.out.println("\n  [AI Keresés] Minimax mélység=" + melyseg
            + (alfaBetaEngedelyezve ? " (alfa-béta metszéssel)" : " (metszés nélkül)"));
        System.out.println("  Vizsgált lépések:");

        int alfa = Integer.MIN_VALUE;
        int beta  = Integer.MAX_VALUE;

        for (int[] lepes : lepesek) {
            // Lépés kipróbálása másolaton
            ReversiState uj = allapot.masol();
            uj.makeMove(lepes[0], lepes[1]);

            // Minimalizáló szint következik (az ember lép)
            int ertek = minimax(uj, melyseg - 1, alfa, beta, false);

            System.out.printf("    Lépés: (%d,%d) → értékelés: %d%n",
                lepes[0] + 1, lepes[1] + 1, ertek);

            if (ertek > legjobbErtek) {
                legjobbErtek = ertek;
                legjobbLepes = lepes;
            }
            if (alfaBetaEngedelyezve) {
                alfa = Math.max(alfa, ertek);
            }
        }

        System.out.printf("  → Választott lépés: (%d,%d), Értéke: %d%n",
            legjobbLepes[0] + 1, legjobbLepes[1] + 1, legjobbErtek);
        System.out.printf("  → Vizsgált állapotok: %d, Alfa-béta metszések: %d%n",
            vizsgaltAllapotok, alfaBetaMetszes);

        return legjobbLepes;
    }

    // =========================================================
    // Minimax rekurzív keresés
    // =========================================================

    /**
     * Rekurzív minimax algoritmus alfa-béta metszéssel.
     *
     * @param allapot       Aktuális állapot
     * @param maradekMelyseg Hány szinttel mehetünk még mélyebbre
     * @param alfa          A maximalizáló legjobb garantált értéke eddig
     * @param beta          A minimalizáló legjobb garantált értéke eddig
     * @param maximalizal   true → AI (fehér) lép, false → ember (fekete) lép
     * @return Az állapot minimax értéke
     */
    private int minimax(ReversiState allapot, int maradekMelyseg,
                        int alfa, int beta, boolean maximalizal) {
        vizsgaltAllapotok++;

        // --- Kilépési feltételek ---
        if (maradekMelyseg == 0 || allapot.isGameOver()) {
            return allapot.evaluate();
        }

        List<int[]> lepesek = allapot.getValidMoves();

        // Ha nincs lépés → a másik játékos következik (kimaradás)
        if (lepesek.isEmpty()) {
            ReversiState kimaradt = allapot.masol();
            kimaradt.aktualisJatekos = (kimaradt.aktualisJatekos == ReversiState.FEKETE)
                ? ReversiState.FEHER : ReversiState.FEKETE;
            return minimax(kimaradt, maradekMelyseg - 1, alfa, beta, !maximalizal);
        }

        // --- Maximalizáló szint (AI / fehér) ---
        if (maximalizal) {
            int maxErtek = Integer.MIN_VALUE;
            for (int[] lepes : lepesek) {
                ReversiState uj = allapot.masol();
                uj.makeMove(lepes[0], lepes[1]);
                int ertek = minimax(uj, maradekMelyseg - 1, alfa, beta, false);
                maxErtek = Math.max(maxErtek, ertek);

                if (alfaBetaEngedelyezve) {
                    alfa = Math.max(alfa, ertek);
                    if (beta <= alfa) {
                        alfaBetaMetszes++;
                        break; // béta-metszés: a minimalizáló nem választaná ezt az ágat
                    }
                }
            }
            return maxErtek;

        // --- Minimalizáló szint (ember / fekete) ---
        } else {
            int minErtek = Integer.MAX_VALUE;
            for (int[] lepes : lepesek) {
                ReversiState uj = allapot.masol();
                uj.makeMove(lepes[0], lepes[1]);
                int ertek = minimax(uj, maradekMelyseg - 1, alfa, beta, true);
                minErtek = Math.min(minErtek, ertek);

                if (alfaBetaEngedelyezve) {
                    beta = Math.min(beta, ertek);
                    if (beta <= alfa) {
                        alfaBetaMetszes++;
                        break; // alfa-metszés: a maximalizáló nem választaná ezt az ágat
                    }
                }
            }
            return minErtek;
        }
    }

    // =========================================================
    // Getter-ek a statisztikákhoz
    // =========================================================

    public int getVizsgaltAllapotok() { return vizsgaltAllapotok; }
    public int getAlfaBetaMetszes()   { return alfaBetaMetszes; }
    public int getLegjobbErtek()      { return legjobbErtek; }
    public int getMelyseg()           { return melyseg; }

    /** Módosítja a keresési mélységet menet közben is. */
    public void setMelyseg(int melyseg) { this.melyseg = melyseg; }
}
