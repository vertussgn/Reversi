package com.reversi;

import java.util.List;
import java.util.Scanner;

/**
 * ReversiGame – A játék vezérlőosztálya
 *
 * Felelős:
 *   - A játékciklus kezeléséért (ember vs. AI)
 *   - A tábla konzolra való kiírásáért
 *   - A felhasználói bemenet feldolgozásáért
 *   - A játék eredményének meghatározásáért
 *
 * Indítás: java ReversiGame
 */
public class ReversiGame {

    // =========================================================
    // Mezők
    // =========================================================

    private ReversiState allapot;
    private MinimaxAI ai;
    private Scanner scanner;
    private int korSzam;

    // ANSI színkódok a szép konzolos megjelenítéshez
    private static final String RESET  = "\u001B[0m";
    private static final String FEKETE_SZIN = "\u001B[30;47m"; // fekete betű, fehér háttér
    private static final String FEHER_SZIN  = "\u001B[37;40m"; // fehér betű, fekete háttér
    private static final String ZOLD   = "\u001B[32m";
    private static final String SARGA  = "\u001B[33m";
    private static final String PIROS  = "\u001B[31m";
    private static final String CYAN   = "\u001B[36m";
    private static final String BOLD   = "\u001B[1m";

    // =========================================================
    // Konstruktor
    // =========================================================

    public ReversiGame(int aiMelyseg, boolean alfaBeta) {
        this.allapot = new ReversiState();
        this.ai      = new MinimaxAI(aiMelyseg, alfaBeta);
        this.scanner = new Scanner(System.in);
        this.korSzam = 0;
    }

    // =========================================================
    // Fő játékciklus
    // =========================================================

    /**
     * Elindítja és futtatja a teljes játékot a végéig.
     */
    public void jatszd() {
        kiirFejlec();

        while (!allapot.isGameOver()) {
            korSzam++;
            System.out.println("\n" + BOLD + "═══════════════════════════════════════" + RESET);
            System.out.println(BOLD + "  " + korSzam + ". KÖR – "
                + jatekosNev(allapot.aktualisJatekos) + " lép" + RESET);
            System.out.println(BOLD + "═══════════════════════════════════════" + RESET);

            kiirTabla();
            kiirPontszam();

            List<int[]> lepesek = allapot.getValidMoves();

            if (lepesek.isEmpty()) {
                // Nincs érvényes lépés → kimaradás
                System.out.println(SARGA + "  ⚠ " + jatekosNev(allapot.aktualisJatekos)
                    + "-nak nincs érvényes lépése → KÖR KIMARAD" + RESET);
                allapot.aktualisJatekos = (allapot.aktualisJatekos == ReversiState.FEKETE)
                    ? ReversiState.FEHER : ReversiState.FEKETE;
                continue;
            }

            if (allapot.aktualisJatekos == ReversiState.FEKETE) {
                // Emberi lépés
                emberLepes(lepesek);
            } else {
                // AI lépés
                aiLepes();
            }
        }

        // Játék vége
        jatekVege();
    }

    // =========================================================
    // Emberi lépés kezelése
    // =========================================================

    private void emberLepes(List<int[]> lepesek) {
        System.out.println(ZOLD + "\n  Az Ön érvényes lépései:" + RESET);
        for (int i = 0; i < lepesek.size(); i++) {
            System.out.printf("    %2d. → sor: %d, oszlop: %d%n",
                i + 1, lepesek.get(i)[0] + 1, lepesek.get(i)[1] + 1);
        }

        int sor = -1, oszlop = -1;
        boolean ervenyes = false;

        while (!ervenyes) {
            System.out.print(ZOLD + "\n  Adja meg a lépést (sor oszlop, pl. '3 4'): " + RESET);
            try {
                String sor_bev = scanner.next();
                if (sor_bev.equalsIgnoreCase("q") || sor_bev.equalsIgnoreCase("quit")) {
                    System.out.println(SARGA + "\n  Játék megszakítva." + RESET);
                    System.exit(0);
                }
                sor    = Integer.parseInt(sor_bev) - 1;
                oszlop = Integer.parseInt(scanner.next()) - 1;

                if (allapot.ervenyes_e(sor, oszlop, ReversiState.FEKETE)) {
                    ervenyes = true;
                } else {
                    System.out.println(PIROS + "  ✗ Érvénytelen lépés! Próbálja újra." + RESET);
                }
            } catch (NumberFormatException e) {
                System.out.println(PIROS + "  ✗ Érvénytelen bemenet! Számokat adjon meg." + RESET);
                scanner.nextLine();
            }
        }

        System.out.printf(CYAN + "\n  ✓ Ön lép: (%d, %d)%n" + RESET, sor + 1, oszlop + 1);
        allapot.makeMove(sor, oszlop);
    }

    // =========================================================
    // AI lépés kezelése
    // =========================================================

    private void aiLepes() {
        System.out.println(CYAN + "\n  AI gondolkodik..." + RESET);
        long kezdet = System.currentTimeMillis();

        int[] lepes = ai.legjobbLepes(allapot);

        long eltelt = System.currentTimeMillis() - kezdet;

        if (lepes != null) {
            System.out.printf(CYAN + "\n  ✓ AI lép: (%d, %d) – Gondolkodási idő: %d ms%n" + RESET,
                lepes[0] + 1, lepes[1] + 1, eltelt);
            allapot.makeMove(lepes[0], lepes[1]);
        } else {
            System.out.println(SARGA + "  AI-nak nincs lépése (váratlan hiba)." + RESET);
        }
    }

    // =========================================================
    // Tábla kiírása konzolra
    // =========================================================

    /**
     * Kiírja a teljes játéktáblát az érvényes lépésekkel együtt.
     * Jelölések:
     *   ● = fekete korong (ember)
     *   ○ = fehér korong (AI)
     *   · = üres mező
     *   * = lehetséges lépés (aktuális játékos)
     */
    public void kiirTabla() {
        System.out.println();
        System.out.println("     1   2   3   4   5   6   7   8");
        System.out.println("   ┌───┬───┬───┬───┬───┬───┬───┬───┐");

        // Érvényes lépések megjelölése
        boolean[][] lehetseges = new boolean[8][8];
        for (int[] l : allapot.getValidMoves()) {
            lehetseges[l[0]][l[1]] = true;
        }

        for (int sor = 0; sor < ReversiState.MERET; sor++) {
            System.out.printf(" %d │", sor + 1);
            for (int oszlop = 0; oszlop < ReversiState.MERET; oszlop++) {
                int mezo = allapot.tabla[sor][oszlop];
                if (mezo == ReversiState.FEKETE) {
                    System.out.print(" ● ");
                } else if (mezo == ReversiState.FEHER) {
                    System.out.print(" ○ ");
                } else if (lehetseges[sor][oszlop]) {
                    System.out.print(SARGA + " · " + RESET);
                } else {
                    System.out.print("   ");
                }
                System.out.print("│");
            }
            System.out.println();
            if (sor < 7) {
                System.out.println("   ├───┼───┼───┼───┼───┼───┼───┼───┤");
            }
        }
        System.out.println("   └───┴───┴───┴───┴───┴───┴───┴───┘");
        System.out.println("   ● = Fekete (Ön)   ○ = Fehér (AI)   · = lehetséges lépés");
    }

    // =========================================================
    // Pontszám kiírása
    // =========================================================

    private void kiirPontszam() {
        int fekete = allapot.korongokSzama(ReversiState.FEKETE);
        int feher  = allapot.korongokSzama(ReversiState.FEHER);
        System.out.printf("%n  Pontszám → ● Fekete (Ön): %d  |  ○ Fehér (AI): %d%n",
            fekete, feher);
    }

    // =========================================================
    // Játék vége
    // =========================================================

    private void jatekVege() {
        System.out.println("\n" + BOLD + "╔═══════════════════════════════════════╗");
        System.out.println(        "║           J Á T É K  V É G E           ║");
        System.out.println(        "╚═══════════════════════════════════════╝" + RESET);

        kiirTabla();

        int fekete = allapot.korongokSzama(ReversiState.FEKETE);
        int feher  = allapot.korongokSzama(ReversiState.FEHER);
        int gyoztes = allapot.getGyoztes();

        System.out.printf("%n  Végeredmény:%n");
        System.out.printf("    ● Fekete (Ön):  %d korong%n", fekete);
        System.out.printf("    ○ Fehér (AI):   %d korong%n", feher);
        System.out.printf("    Összes kör:     %d%n%n", korSzam);

        if (gyoztes == ReversiState.FEKETE) {
            System.out.println(ZOLD + BOLD + "  🎉 GRATULÁLOK! Ön nyert!" + RESET);
        } else if (gyoztes == ReversiState.FEHER) {
            System.out.println(PIROS + BOLD + "  🤖 Az AI nyert! Próbálja újra!" + RESET);
        } else {
            System.out.println(SARGA + BOLD + "  🤝 DÖNTETLEN!" + RESET);
        }
    }

    // =========================================================
    // Fejléc
    // =========================================================

    private void kiirFejlec() {
        System.out.println(BOLD + CYAN);
        System.out.println("  ╔════════════════════════════════════════╗");
        System.out.println("  ║       R E V E R S I  (Othello)         ║");
        System.out.println("  ║     Ember vs. Minimax AI Játék          ║");
        System.out.println("  ╚════════════════════════════════════════╝" + RESET);
        System.out.println("  AI mélység: " + ai.getMelyseg() + " szint (alfa-béta metszéssel)");
        System.out.println("  Kilépés: 'q' beírásával bármikor");
        System.out.println("  Ön: ● Fekete, AI: ○ Fehér, Fekete kezd");
    }

    // =========================================================
    // Segéd
    // =========================================================

    private String jatekosNev(int jatekos) {
        return (jatekos == ReversiState.FEKETE) ? "● Fekete (Ön)" : "○ Fehér (AI)";
    }
}
