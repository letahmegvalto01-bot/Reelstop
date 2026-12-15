package hu.atlas.mentor;

import java.util.List;
import java.util.Random;

/** Tiszta Java logika (Android nélkül), hogy tesztelhető legyen. Napok: epochDay. */
final class Logic {
    static final int MAX_EXCUSES = 3; // 30 naponként

    // Emelt szintű írásbeli, négy külön kategória (szóbeli nincs)
    static final String[] CATS = {"Töri rövid feladatok", "Töri esszé", "Angol esszé (íráskészség)", "Angol többi (olvasás, nyelvhelyesség, hallás)"};
    static final int[] MAX = {50, 50, 30, 90};

    static final String[][] TOPICS = {
        {"Ókori Athén és Róma", "A középkori Európa", "Az Árpád-kor", "A középkori magyar királyság fénykora", "A felfedezések és a reformáció",
         "A török kor és a három részre szakadt ország", "A Rákóczi-szabadságharc és a 18. század", "A francia forradalom és Napóleon kora",
         "A reformkor", "1848–49", "A dualizmus", "Az első világháború és Trianon", "A Horthy-korszak", "Totális diktatúrák",
         "A második világháború és a holokauszt", "A Rákosi-korszak és 1956", "A Kádár-korszak", "A hidegháború és a rendszerváltás"},
        {"Igeidők", "Feltételes mondatok", "Szenvedő szerkezet", "Függő beszéd", "Gerund és infinitive", "Módbeli segédigék",
         "Vonatkozó mellékmondatok", "Szóképzés", "Elöljárós igék (phrasal verbs)", "Kötőszavak és szövegkohézió",
         "Az esszé felépítése", "Formális levél és e-mail"}};

    static float percent(float points, int cat) { return points * 100f / MAX[cat]; }

    static float points(float percent, int cat) { return percent * MAX[cat] / 100f; }

    /** Érdemjegy az emelt szintű ponthatárok szerint. */
    static int grade(float percent) {
        return percent >= 60 ? 5 : percent >= 47 ? 4 : percent >= 33 ? 3 : percent >= 25 ? 2 : 1;
    }

    /** Írásbeli becslés egy tantárgyra a két kategória százalékából, pontsúlyozva. */
    static float written(int subject, float first, float second) {
        int a = subject * 2, b = a + 1;
        return (first * MAX[a] + second * MAX[b]) / (MAX[a] + MAX[b]);
    }

    /** Az utolsó (legfeljebb) 3 átlaga mínusz az előtte lévő 3 átlaga; NaN, ha kevés az adat. */
    static float trend(List<Float> values) {
        int n = values.size();
        if (n < 2) return Float.NaN;
        int k = Math.min(3, n / 2);
        float now = 0, before = 0;
        for (int i = 0; i < k; i++) {
            now += values.get(n - 1 - i);
            before += values.get(n - 1 - k - i);
        }
        return (now - before) / k;
    }

    static int current(int streak, long last, long today) {
        return last >= 0 && today - last <= 2 ? streak : 0;
    }

    static int study(int streak, long last, long today) {
        if (last >= today) return streak;
        return last == today - 1 ? streak + 1 : 1;
    }

    /** Melyik napot lehet igazolni? -1, ha nincs mit. Először a tegnapot. */
    static long excusable(int streak, long last, long today) {
        if (streak <= 0 || last < 0) return -1;
        if (last == today - 2) return today - 1;
        if (last == today - 1) return today;
        return -1;
    }

    static final String[] OPEN = {"Jelentés a laborból:", "Figyelj, zseni.", "Rendszerüzenet:", "Friss adat érkezett.",
        "Halló, itt a központ.", "Gyors eligazítás:", "A radarom szerint ideje.", "Küldetés vár.",
        "Kapcsolat létrejött.", "Nem zavarlak sokáig.", "Energiaszint ellenőrizve.", "Új nap, új pálya.", "ATLAS online."};
    // %1$s kategória, %2$s témakör, %3$d hátralévő nap
    static final String[] BODY = {"Ma várok egy eredményt: %1$s.", "Még %3$d nap a vizsgáig. Nézd át ezt: %2$s.",
        "Jöhet egy emelt feladatsor: %1$s. Írd be a pontod.", "Nézd át ma: %2$s.",
        "%1$s: told ki a százalékod. Várom a számot.", "25 perc fókusz erre: %2$s.",
        "%3$d nap. Egy feladatrész ma belefér: %1$s.", "Kezdd 5 perccel: %2$s. A többi jön magától.",
        "Mai célpont: %1$s. Pont és százalék kell.", "Ha ma átveszed ezt, holnap könnyebb: %2$s.",
        "Mérjünk egyet: %1$s."};
    static final String[] CLOSE = {"Indulhatunk?", "Válaszolj, ha megvan.", "A streak figyel.", "Hiszek benned, de bizonyíts.",
        "Egy pohár víz, aztán rajta.", "Írd meg, hogy haladsz.", "Nincs varázslat, csak rutin.", "Te vagy a fejlesztés alatt álló prototípus.",
        "Kicsi lépés, nagy különbség.", "Várom a jelentést.", "Mutasd meg, mit tudsz."};
    static final String[] BOSS = {"A Főnök üzeni: „A zsenialitás szuper, de a feladatsor attól még nem oldja meg magát.”",
        "A Főnök üzeni: „Én is halogattam egyszer. Felrobbant a kávéfőző. Tanulj.”",
        "A Főnök üzeni: „A jó páncél sok apró lemezből áll. A jó érettségi is.”",
        "A Főnök üzeni: „Ha a görgetésből lenne érettségi, már diplomád volna.”",
        "A Főnök üzeni: „Nem kell tökéletesnek lennie. Működnie kell. Kezdd el.”",
        "A Főnök üzeni: „Az 1.0-s verzió mindig béna. Ezért kezdjük időben.”",
        "A Főnök üzeni: „Lenyűgöz a kifogásaid kreativitása. Most ezt fordítsd a tanulásra.”"};

    /** n-edik üzenet: 13*11*11 = 1573 különböző, ismétlés csak a teljes kör után. */
    static String message(int n, String category, String topic, long daysLeft, boolean boss) {
        int size = OPEN.length * BODY.length * CLOSE.length;
        int i = (int) Math.floorMod((long) n * 602 + 7, (long) size); // 602 relatív prím a mérethez
        String body = String.format(BODY[i / OPEN.length % BODY.length], category, topic, (int) daysLeft);
        String text = OPEN[i % OPEN.length] + " " + body + " " + CLOSE[i / (OPEN.length * BODY.length)];
        if (boss && Math.floorMod(n, 3) == 2) text = BOSS[Math.floorMod(n / 3, BOSS.length)] + " " + body;
        return text;
    }

    static String pick(String... options) {
        return options[new Random().nextInt(options.length)];
    }
}
