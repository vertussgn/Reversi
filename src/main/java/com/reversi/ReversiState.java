package com.reversi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ReversiState - Az állapottér reprezentációja
 *
 * Tartalmazza a 8×8-as játéktáblát és az aktuális játékost.
 * Megvalósítja az érvényes lépések keresését, a lépés végrehajtását,
 * a játék végének ellenőrzését és a heurisztikus értékelést.
 *
 * Tábla kódolás:
 *   0 = üres mező
 *   1 = fekete játékos korongja
 *   2 = fehér játékos korongja (AI)
 */
public class ReversiState {

    // =========================================================
    // Konstansok
    // =========================================================

    public static final int URES   = 0;
    public static final int FEKETE = 1;  // emberi játékos
    public static final int FEHER  = 2;  // AI játékos

    /** A pálya mérete – rögzített 8×8 (dokumentáció szerint: MERET) */
    public static final int MERET = 8;

    // Mind a 8 irány (sor-delta, oszlop-delta)
    private static final int[][] IRANYOK = {
            {-1, -1}, {-1, 0}, {-1, 1},
            { 0, -1},           { 0, 1},
            { 1, -1}, { 1, 0}, { 1, 1}
    };

    // Sarkok koordinátái – ezek a legértékesebb mezők
    private static final int[][] SARKOK = {{0,0},{0,7},{7,0},{7,7}};

    /**
     * Sarok melletti szomszédos mezők csoportosítva saronként.
     * Csak akkor számítanak hátrányosnak, ha az adott sarok még üres.
     * Sor: [sarokIndex][szomszéd] → {sor, oszlop}
     */
    private static final int[][][] SAROK_MELLETTI = {
            {{0,1},{1,0},{1,1}},   // (0,0) sarok szomszédai
            {{0,6},{1,6},{1,7}},   // (0,7) sarok szomszédai
            {{6,0},{6,1},{7,1}},   // (7,0) sarok szomszédai
            {{6,6},{6,7},{7,6}}    // (7,7) sarok szomszédai
    };

    // =========================================================
    // Adattagok
    // =========================================================

    /** A játéktábla: int[sor][oszlop], értékek: 0=üres, 1=fekete, 2=fehér */
    public int[][] tabla;

    /** Az éppen következő játékos (1=fekete, 2=fehér) */
    public int aktualisJatekos;

    // =========================================================
    // Konstruktorok
    // =========================================================

    /**
     * Alapállapot: középen 4 korong szimmetrikusan elhelyezve.
     * A fekete (emberi) játékos kezd.
     */
    public ReversiState() {
        tabla = new int[MERET][MERET];
        // Kezdő elrendezés
        tabla[3][3] = FEHER;
        tabla[3][4] = FEKETE;
        tabla[4][3] = FEKETE;
        tabla[4][4] = FEHER;
        aktualisJatekos = FEKETE;
    }

    /**
     * Paraméteres konstruktor – külső kezdőállapot megadásával.
     * A dokumentáció szerint: "konstruktor, amely paraméterként megkapja a kezdőállapotot".
     *
     * @param kezdoTabla   8x8-as int tömb (0=üres, 1=fekete, 2=fehér)
     * @param kezdoJatekos Az első lépő játékos (FEKETE vagy FEHER)
     */
    public ReversiState(int[][] kezdoTabla, int kezdoJatekos) {
        this.tabla = new int[MERET][MERET];
        for (int i = 0; i < MERET; i++) {
            this.tabla[i] = Arrays.copyOf(kezdoTabla[i], MERET);
        }
        this.aktualisJatekos = kezdoJatekos;
    }

    /**
     * Másoló konstruktor – mély másolatot készít (kereséshez szükséges).
     */
    public ReversiState(ReversiState eredeti) {
        this.tabla = new int[MERET][MERET];
        for (int i = 0; i < MERET; i++) {
            this.tabla[i] = Arrays.copyOf(eredeti.tabla[i], MERET);
        }
        this.aktualisJatekos = eredeti.aktualisJatekos;
    }

    // =========================================================
    // Érvényes lépések keresése
    // =========================================================

    /**
     * Visszaadja az aktuális játékos összes érvényes lépését.
     * Egy lépés érvényes, ha:
     *   1. A célmező üres.
     *   2. Legalább egy irányban van az aktuális játékos korongja,
     *      amellyel "közrefog" legalább egy ellenfél korongot.
     *
     * @return Lista [sor, oszlop] tömbpárokból
     */
    public List<int[]> getValidMoves() {
        List<int[]> ervenyes = new ArrayList<>();
        for (int sor = 0; sor < MERET; sor++) {
            for (int oszlop = 0; oszlop < MERET; oszlop++) {
                if (ervenyes_e(sor, oszlop, aktualisJatekos)) {
                    ervenyes.add(new int[]{sor, oszlop});
                }
            }
        }
        return ervenyes;
    }

    /**
     * Ellenőrzi, hogy az adott mező érvényes lépés-e a megadott játékosnak.
     */
    public boolean ervenyes_e(int sor, int oszlop, int jatekos) {
        if (tabla[sor][oszlop] != URES) return false;
        int ellenfél = (jatekos == FEKETE) ? FEHER : FEKETE;

        for (int[] irany : IRANYOK) {
            int r = sor + irany[0];
            int c = oszlop + irany[1];
            boolean vanEllenfél = false;

            // Haladunk az irányban, amíg ellenfél korongot találunk
            while (ervenyes_koordinata(r, c) && tabla[r][c] == ellenfél) {
                vanEllenfél = true;
                r += irany[0];
                c += irany[1];
            }
            // Ha az ellenfél sor végén a saját korongunk van → érvényes
            if (vanEllenfél && ervenyes_koordinata(r, c) && tabla[r][c] == jatekos) {
                return true;
            }
        }
        return false;
    }

    // =========================================================
    // Lépés végrehajtása
    // =========================================================

    /**
     * Végrehajtja az (sor, oszlop) lépést az aktuális játékosnak.
     * Lerakja a korongot, átfordítja az összes közrefogott ellenfél korongot,
     * majd átadja a kört a másik játékosnak.
     *
     * @param sor    célsor (0-7)
     * @param oszlop céloszlop (0-7)
     * @return igaz, ha a lépés végrehajtható volt
     */
    /**
     * makeMove – Lépés végrehajtása a Reversi szabályai szerint.
     *
     * ┌─────────────────────────────────────────────────────────────┐
     * │  ALGORITMUS LEÍRÁSA                                         │
     * │                                                             │
     * │  1. Érvényességi ellenőrzés: a mező üres-e, és van-e       │
     * │     legalább egy irányban közrefogható ellenfél korong?     │
     * │     Ha nem → return false, a tábla változatlan marad.      │
     * │                                                             │
     * │  2. Korong lerakása: a célmezőre kerül az aktuális         │
     * │     játékos korongja.                                       │
     * │                                                             │
     * │  3. Átfordítás mind a 8 irányban:                          │
     * │     a) Végighaladunk az irányban, összegyűjtve az           │
     * │        ellenfél korongjait egy ideiglenes listába.          │
     * │     b) Ha a sor végén SAJÁT korongot találunk (lezárás),   │
     * │        az összes összegyűjtött ellenfél korong átfordul.    │
     * │     c) Ha a sor üres mezőn, táblán kívülen, vagy saját     │
     * │        korong nélkül végződik → NEM fordítunk ebben az     │
     * │        irányban (a lista eldobásra kerül).                  │
     * │                                                             │
     * │  4. Játékos csere: az ellenfél következik.                 │
     * └─────────────────────────────────────────────────────────────┘
     *
     * Vizsgált irányok (IRANYOK tömb):
     *   ↖ ↑ ↗
     *   ←   →
     *   ↙ ↓ ↘
     *
     * @param sor    Célsor    (0–7, 0-indexelt)
     * @param oszlop Céloszlop (0–7, 0-indexelt)
     * @return true  – a lépés érvényes volt és végrehajtódott
     *         false – érvénytelen lépés, a tábla változatlan
     */
    public boolean makeMove(int sor, int oszlop) {

        // ── 1. ÉRVÉNYESSÉGI ELLENŐRZÉS ────────────────────────────────────
        // Az ervenyes_e() megvizsgálja:
        //   • a mező üres-e
        //   • legalább egy irányban van-e közrefogható ellenfél korong
        // Ha nem érvényes, a tábla állapota változatlan marad.
        if (!ervenyes_e(sor, oszlop, aktualisJatekos)) {
            return false;
        }

        // Az ellenfél azonosítója (a lépés előtt rögzítjük, mert
        // az aktualisJatekos a lépés végén megváltozik)
        final int lepo     = aktualisJatekos;
        final int ellenfél = (lepo == FEKETE) ? FEHER : FEKETE;

        // ── 2. KORONG LERAKÁSA ────────────────────────────────────────────
        // A célmezőre kerül a lépő játékos korongja.
        tabla[sor][oszlop] = lepo;

        // ── 3. ÁTFORDÍTÁS MIND A 8 IRÁNYBAN ──────────────────────────────
        for (int[] irany : IRANYOK) {

            // Léptetési vektor: irany[0]=sor-delta, irany[1]=oszlop-delta
            int dr = irany[0];
            int dc = irany[1];

            // Gyűjtőlista: az ebben az irányban talált ellenfél korongok.
            // Csak akkor fordítjuk át őket, ha a sor végén saját korong zár.
            List<int[]> jeloltek = new ArrayList<>();

            // Szomszéd koordináták az adott irányban
            int r = sor + dr;
            int c = oszlop + dc;

            // Addig haladunk, amíg ellenfél korongot találunk (nem saját, nem üres,
            // nem a tábla szélén kívül).
            while (ervenyes_koordinata(r, c) && tabla[r][c] == ellenfél) {
                jeloltek.add(new int[]{r, c});  // jelölt az átfordításra
                r += dr;
                c += dc;
            }

            // Lezárási feltétel: a sor végén saját korong kell.
            //   • Ha jeloltek üres → nincs mit fordítani ebben az irányban.
            //   • Ha a végpont táblán kívüli, üres, vagy ellenfél → nem zár, skip.
            //   • Ha saját korong áll a végponton → ÁTFORDÍTÁS.
            if (!jeloltek.isEmpty()
                    && ervenyes_koordinata(r, c)
                    && tabla[r][c] == lepo) {

                // Minden jelölt ellenfél korong átfordul a lépő játékos színére
                for (int[] mezo : jeloltek) {
                    tabla[mezo[0]][mezo[1]] = lepo;
                }
            }
            // Ha a feltétel nem teljesül, a jeloltek lista egyszerűen eldobódik,
            // a tábla ebben az irányban változatlan marad.
        }

        // ── 4. JÁTÉKOS CSERE ──────────────────────────────────────────────
        // Az ellenfél következik. (Kimaradást a hívó réteg – ReversiGameAdapter
        // – kezeli, mivel az az aktualisJatekos és a getValidMoves() alapján
        // dönti el, hogy kell-e kört ugrani.)
        aktualisJatekos = ellenfél;

        return true;
    }

    // =========================================================
    // Játék vége ellenőrzés
    // =========================================================

    /**
     * A játék véget ér, ha:
     *   - A tábla tele van, VAGY
     *   - Egyik játékosnak sincs érvényes lépése.
     */
    public boolean isGameOver() {
        if (tablaTele()) return true;
        if (!vanLepese(FEKETE) && !vanLepese(FEHER)) return true;
        return false;
    }

    /**
     * Visszaadja a győztest (1=fekete, 2=fehér, 0=döntetlen).
     */
    public int getGyoztes() {
        int fekete = korongokSzama(FEKETE);
        int feher  = korongokSzama(FEHER);
        if (fekete > feher) return FEKETE;
        if (feher > fekete) return FEHER;
        return 0; // döntetlen
    }

    // =========================================================
    // Heurisztikus értékelő függvény (AI számára)
    // =========================================================

    /**
     * Heurisztikus értékelés a fehér (AI) szemszögéből.
     * Pozitív érték → fehérnek kedvező, negatív → feketének kedvező.
     *
     * Összetevők:
     *   1. Korongkülönbség (súly: 10)
     *   2. Sarkok elfoglalása (súly: 800)
     *   3. Sarok melletti veszélyes mezők (súly: -380)
     *   4. Szélmezők stabilitása (súly: 20)
     *   5. Mobilitás – érvényes lépések aránya (súly: 78)
     */
    public int evaluate() {
        if (isGameOver()) {
            int gyoztes = getGyoztes();
            if (gyoztes == FEHER)  return Integer.MAX_VALUE / 2;
            if (gyoztes == FEKETE) return Integer.MIN_VALUE / 2;
            return 0;
        }

        int ertek = 0;

        // --- 1. Korongkülönbség ---
        int feherKorong = korongokSzama(FEHER);
        int feketeKorong = korongokSzama(FEKETE);
        int osszesKorong = feherKorong + feketeKorong;
        if (osszesKorong > 0) {
            ertek += 10 * (feherKorong - feketeKorong);
        }

        // --- 2. Sarkok ---
        int feherSarok = 0, feketeSarok = 0;
        for (int[] sarok : SARKOK) {
            if (tabla[sarok[0]][sarok[1]] == FEHER)  feherSarok++;
            if (tabla[sarok[0]][sarok[1]] == FEKETE) feketeSarok++;
        }
        ertek += 800 * (feherSarok - feketeSarok);

        // --- 3. Sarok melletti veszélyes mezők (csak ha a sarok üres) ---
        // A SARKOK és SAROK_MELLETTI osztályszintű konstansokat használjuk,
        // hogy elkerüljük a duplikált adatdefiníciót.
        int feherVeszely = 0, feketeVeszely = 0;
        for (int i = 0; i < SARKOK.length; i++) {
            int sr = SARKOK[i][0], sc = SARKOK[i][1];
            if (tabla[sr][sc] == URES) {  // csak ha a sarok még szabad
                for (int[] sz : SAROK_MELLETTI[i]) {
                    if (tabla[sz[0]][sz[1]] == FEHER)  feherVeszely++;
                    if (tabla[sz[0]][sz[1]] == FEKETE) feketeVeszely++;
                }
            }
        }
        ertek += -380 * (feherVeszely - feketeVeszely);

        // --- 4. Szélmezők stabilitása ---
        ertek += 20 * (szelmezokSzama(FEHER) - szelmezokSzama(FEKETE));

        // --- 5. Mobilitás ---
        int feherMobil = mobilitas(FEHER);
        int feketeMobil = mobilitas(FEKETE);
        if (feherMobil + feketeMobil > 0) {
            ertek += 78 * (feherMobil - feketeMobil) / (feherMobil + feketeMobil + 1);
        }

        return ertek;
    }

    // =========================================================
    // Segédmetódusok
    // =========================================================

    /** Megszámolja az adott játékos korongjait. */
    public int korongokSzama(int jatekos) {
        int db = 0;
        for (int[] sor : tabla)
            for (int mezo : sor)
                if (mezo == jatekos) db++;
        return db;
    }

    /** Megszámolja az adott játékos szélső/sarok korongjait (stabil pozíció). */
    private int szelmezokSzama(int jatekos) {
        int db = 0;
        for (int i = 0; i < MERET; i++) {
            if (tabla[0][i] == jatekos) db++;
            if (tabla[7][i] == jatekos) db++;
            if (tabla[i][0] == jatekos) db++;
            if (tabla[i][7] == jatekos) db++;
        }
        return db;
    }

    /** Az adott játékos érvényes lépéseinek száma (mobilitás). */
    private int mobilitas(int jatekos) {
        int db = 0;
        for (int i = 0; i < MERET; i++)
            for (int j = 0; j < MERET; j++)
                if (ervenyes_e(i, j, jatekos)) db++;
        return db;
    }

    /** Van-e lépési lehetősége az adott játékosnak? */
    public boolean vanLepese(int jatekos) {
        for (int i = 0; i < MERET; i++)
            for (int j = 0; j < MERET; j++)
                if (ervenyes_e(i, j, jatekos)) return true;
        return false;
    }

    /** Tele van-e a tábla? */
    private boolean tablaTele() {
        for (int[] sor : tabla)
            for (int mezo : sor)
                if (mezo == URES) return false;
        return true;
    }

    /** Érvényes koordináta-e? */
    private boolean ervenyes_koordinata(int r, int c) {
        return r >= 0 && r < MERET && c >= 0 && c < MERET;
    }

    /** Visszaadja a tábla másolatát (nem módosítja az eredetit). */
    public ReversiState masol() {
        return new ReversiState(this);
    }
}