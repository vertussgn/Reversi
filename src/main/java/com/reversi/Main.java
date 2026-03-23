package com.reversi;

import java.util.List;
import java.util.Scanner;

/**
 * Main – Belépési pont és demó / tesztelő
 *
 * Lehetőségek:
 *   1. Normál játék: ember vs AI (interaktív)
 *   2. Demó: automatikus tesztjáték, amely bemutatja a minimax keresést
 *   3. AI vs AI: két AI játszik egymás ellen különböző mélységgel
 *
 * Fordítás:  javac *.java
 * Futtatás:  java Main
 */
public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("\n╔═══════════════════════════════════════╗");
        System.out.println("║         REVERSI – FŐMENÜ              ║");
        System.out.println("╠═══════════════════════════════════════╣");
        System.out.println("║  1. Játék ember vs. AI                ║");
        System.out.println("║  2. Demó – Keresési fa bemutatása     ║");
        System.out.println("║  3. AI vs. AI teszt                   ║");
        System.out.println("╚═══════════════════════════════════════╝");
        System.out.print("Választás (1-3): ");

        int valasztas = 1;
        try { valasztas = Integer.parseInt(sc.nextLine().trim()); }
        catch (Exception e) { valasztas = 1; }

        switch (valasztas) {
            case 1 -> jatekEmberAI(sc);
            case 2 -> demoKeresesiBefa();
            case 3 -> aiVsAiTeszt();
            default -> jatekEmberAI(sc);
        }
    }

    // =========================================================
    // 1. Normál játék
    // =========================================================

    private static void jatekEmberAI(Scanner sc) {
        System.out.print("\nAI mélység (1-8, ajánlott: 5): ");
        int melyseg = 5;
        try { melyseg = Integer.parseInt(sc.nextLine().trim()); }
        catch (Exception e) { melyseg = 5; }
        melyseg = Math.max(1, Math.min(8, melyseg));

        ReversiGame jatek = new ReversiGame(melyseg, true);
        jatek.jatszd();
    }

    // =========================================================
    // 2. Demó – keresési fa részletes bemutatása
    // =========================================================

    private static void demoKeresesiBefa() {
        System.out.println("\n╔═══════════════════════════════════════════╗");
        System.out.println("║     DEMÓ – MINIMAX KERESÉSI FA           ║");
        System.out.println("╚═══════════════════════════════════════════╝\n");

        // Kezdőállapot
        ReversiState allapot = new ReversiState();

        System.out.println("Kezdőállapot tábla:");
        new ReversiGame(4, true).kiirTabla(); // csak kiíráshoz

        // Mélység 1: egyszerű, kevés csomópont
        System.out.println("\n--- 1. KÍSÉRLET: Mélység = 1 (alfa-béta NÉLKÜL) ---");
        MinimaxAI ai1 = new MinimaxAI(1, false);
        ReversiState teszt1 = new ReversiState();
        teszt1.aktualisJatekos = ReversiState.FEHER; // AI lép
        int[] lepes1 = ai1.legjobbLepes(teszt1);
        System.out.printf("Eredmény: lépés=(%d,%d), vizsgált=%d, metszés=%d%n",
                lepes1[0]+1, lepes1[1]+1, ai1.getVizsgaltAllapotok(), ai1.getAlfaBetaMetszes());

        // Mélység 3: alfa-béta nélkül
        System.out.println("\n--- 2. KÍSÉRLET: Mélység = 3 (alfa-béta NÉLKÜL) ---");
        MinimaxAI ai2 = new MinimaxAI(3, false);
        ReversiState teszt2 = new ReversiState();
        teszt2.aktualisJatekos = ReversiState.FEHER;
        int[] lepes2 = ai2.legjobbLepes(teszt2);
        System.out.printf("Eredmény: lépés=(%d,%d), vizsgált=%d, metszés=%d%n",
                lepes2[0]+1, lepes2[1]+1, ai2.getVizsgaltAllapotok(), ai2.getAlfaBetaMetszes());

        // Mélység 3: alfa-bétával → összehasonlítás
        System.out.println("\n--- 3. KÍSÉRLET: Mélység = 3 (alfa-béta IGEN) ---");
        MinimaxAI ai3 = new MinimaxAI(3, true);
        ReversiState teszt3 = new ReversiState();
        teszt3.aktualisJatekos = ReversiState.FEHER;
        int[] lepes3 = ai3.legjobbLepes(teszt3);
        System.out.printf("Eredmény: lépés=(%d,%d), vizsgált=%d, metszés=%d%n",
                lepes3[0]+1, lepes3[1]+1, ai3.getVizsgaltAllapotok(), ai3.getAlfaBetaMetszes());

        System.out.println("\n✔ Az alfa-béta metszés UGYANAZT a lépést találja, DE kevesebb állapotot vizsgál!");
        System.out.println("  → Ugyanaz az eredmény, gyorsabban.");

        // Mélység 5 – mély keresés
        System.out.println("\n--- 4. KÍSÉRLET: Mélység = 5 (alfa-béta IGEN) ---");
        MinimaxAI ai4 = new MinimaxAI(5, true);
        ReversiState teszt4 = new ReversiState();
        teszt4.aktualisJatekos = ReversiState.FEHER;
        long t1 = System.currentTimeMillis();
        int[] lepes4 = ai4.legjobbLepes(teszt4);
        long t2 = System.currentTimeMillis();
        System.out.printf("Eredmény: lépés=(%d,%d), vizsgált=%d, metszés=%d, idő=%d ms%n",
                lepes4[0]+1, lepes4[1]+1, ai4.getVizsgaltAllapotok(), ai4.getAlfaBetaMetszes(), t2-t1);

        // Heurisztika bemutatása
        System.out.println("\n--- 5. HEURISZTIKA DEMÓ: sarokelfoglalás ---");
        ReversiState sajatAllapot = new ReversiState();
        // Tegyük fel, fehér elfoglal egy sarkot
        sajatAllapot.tabla[0][0] = ReversiState.FEHER;
        System.out.println("  Táblaértékelés (fehér sarokkal): " + sajatAllapot.evaluate());
        sajatAllapot.tabla[0][0] = ReversiState.FEKETE;
        System.out.println("  Táblaértékelés (fekete sarokkal): " + sajatAllapot.evaluate());
        System.out.println("  → Fehér sarok +800, fekete sarok -800 az AI értékelésben.");

        System.out.println("\n╔═══════════════════════════════════════════╗");
        System.out.println("║              DEMÓ VÉGE                   ║");
        System.out.println("╚═══════════════════════════════════════════╝");
    }

    // =========================================================
    // 3. AI vs. AI teszt
    // =========================================================

    private static void aiVsAiTeszt() {
        System.out.println("\n╔═══════════════════════════════════════════╗");
        System.out.println("║         AI vs. AI TESZTJÁTÉK             ║");
        System.out.println("║  Fekete AI: mélység=3   Fehér AI: mélység=5 ║");
        System.out.println("╚═══════════════════════════════════════════╝\n");

        ReversiState allapot = new ReversiState();
        MinimaxAI fekedeAI = new MinimaxAI(3, true);
        MinimaxAI feherAI  = new MinimaxAI(5, true);

        int korSzam = 0;
        int osszVizsgalt = 0;

        while (!allapot.isGameOver()) {
            korSzam++;
            List<int[]> lepesek = allapot.getValidMoves();

            if (lepesek.isEmpty()) {
                System.out.printf("Kör %2d: %s kimarad (nincs lépés)%n",
                        korSzam, allapot.aktualisJatekos == ReversiState.FEKETE ? "Fekete" : "Fehér");
                allapot.aktualisJatekos = (allapot.aktualisJatekos == ReversiState.FEKETE)
                        ? ReversiState.FEHER : ReversiState.FEKETE;
                continue;
            }

            int[] lepes;
            if (allapot.aktualisJatekos == ReversiState.FEKETE) {
                lepes = fekedeAI.legjobbLepes(allapot);
                osszVizsgalt += fekedeAI.getVizsgaltAllapotok();
            } else {
                lepes = feherAI.legjobbLepes(allapot);
                osszVizsgalt += feherAI.getVizsgaltAllapotok();
            }

            if (lepes != null) {
                System.out.printf("Kör %2d: %s → (%d,%d) | Fekete: %d  Fehér: %d%n",
                        korSzam,
                        allapot.aktualisJatekos == ReversiState.FEKETE ? "Fekete(3)" : "Fehér(5) ",
                        lepes[0]+1, lepes[1]+1,
                        allapot.korongokSzama(ReversiState.FEKETE),
                        allapot.korongokSzama(ReversiState.FEHER));
                allapot.makeMove(lepes[0], lepes[1]);
            }
        }

        int gyoztes = allapot.getGyoztes();
        System.out.println("\n═══════════════════════════════════════");
        System.out.printf("Végeredmény: Fekete=%d, Fehér=%d%n",
                allapot.korongokSzama(ReversiState.FEKETE),
                allapot.korongokSzama(ReversiState.FEHER));
        System.out.println("Győztes: " + (gyoztes == ReversiState.FEKETE ? "Fekete (mélység=3)"
                : gyoztes == ReversiState.FEHER  ? "Fehér (mélység=5)"
                : "Döntetlen"));
        System.out.println("Összes vizsgált állapot: " + osszVizsgalt);
        System.out.println("Összes kör: " + korSzam);
        System.out.println("→ Mélyebb keresés általában jobb eredményt hoz!");
    }
}