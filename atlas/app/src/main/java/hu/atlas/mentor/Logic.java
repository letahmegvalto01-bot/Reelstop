package hu.atlas.mentor;

import java.util.Random;

/** Tiszta Java logika (Android nélkül), hogy tesztelhető legyen. Napok: epochDay. */
final class Logic {
    static final int MAX_EXCUSES = 3; // 30 naponként

    /** Az aktuális streak. Egy kihagyott tegnap még igazolható, ezért addig nem nullázunk. */
    static int current(int streak, long last, long today) {
        return last >= 0 && today - last <= 2 ? streak : 0;
    }

    /** Tanulás rögzítése: új streak érték (last ezután today). */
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

    /** Hány leckének kellett volna mostanra elkészülnie (a vizsga előtti 14 nap ismétlés). */
    static int expected(int total, long start, long exam, long today) {
        long span = Math.max(1, exam - 14 - start);
        long passed = Math.max(0, Math.min(span, today - start));
        return (int) (total * passed / span);
    }

    static final String[] OPEN = {"Jelentés a laborból:", "Figyelj, zseni.", "Rendszerüzenet:", "Friss adat érkezett.",
        "Halló, itt a központ.", "Gyors eligazítás:", "A radarom szerint ideje.", "Küldetés vár.",
        "Kapcsolat létrejött.", "Nem zavarlak sokáig.", "Energiaszint ellenőrizve.", "Új nap, új pálya.", "ATLAS online."};
    static final String[] BODY = {"%s: %s vár rád.", "Még %3$d nap a vizsgáig. Most jön: %2$s (%1$s).",
        "25 perc fókusz, és a(z) „%2$s” pipa (%1$s).", "A jövőbeli éned megköszöni, ha ma átveszed: %2$s (%1$s).",
        "%1$s frontvonal: %2$s. Telefon le, jegyzet elő.", "Egyetlen lecke a feladat: %2$s (%1$s).",
        "%3$d nap. Ebből a mai az, amit még irányítasz: %2$s (%1$s).", "Kezdd 5 perccel: %2$s (%1$s). A többi jön magától.",
        "Mai célpont: %2$s. Tantárgy: %1$s.", "Ha ezt ma letudod, holnap könnyebb: %2$s (%1$s).",
        "Nyisd ki a jegyzetet ennél: %2$s (%1$s)."};
    static final String[] CLOSE = {"Indulhatunk?", "Válaszolj, ha megvan.", "A streak figyel.", "Hiszek benned, de bizonyíts.",
        "Egy pohár víz, aztán rajta.", "Írd meg, hogy haladsz.", "Nincs varázslat, csak rutin.", "Te vagy a fejlesztés alatt álló prototípus.",
        "Kicsi lépés, nagy különbség.", "Várom a jelentést.", "Mutasd meg, mit tudsz."};
    static final String[] BOSS = {"A Főnök üzeni: „A zsenialitás szuper, de a lecke attól még nem tanulja meg magát.”",
        "A Főnök üzeni: „Én is halogattam egyszer. Felrobbant a kávéfőző. Tanulj.”",
        "A Főnök üzeni: „A jó páncél sok apró lemezből áll. A jó érettségi is.”",
        "A Főnök üzeni: „Ha a görgetésből lenne érettségi, már diplomád volna.”",
        "A Főnök üzeni: „Nem kell tökéletesnek lennie. Működnie kell. Kezdd el.”",
        "A Főnök üzeni: „Az 1.0-s verzió mindig béna. Ezért kezdjük időben.”",
        "A Főnök üzeni: „Lenyűgöz a kifogásaid kreativitása. Most ezt fordítsd a leckére.”"};

    /** n-edik üzenet: 13*11*11 = 1573 különböző, ismétlés csak a teljes kör után. */
    static String message(int n, String subject, String lesson, long daysLeft, boolean boss) {
        int size = OPEN.length * BODY.length * CLOSE.length;
        int i = (int) Math.floorMod((long) n * 602 + 7, (long) size); // 602 relatív prím a mérethez
        String body = String.format(BODY[i / OPEN.length % BODY.length], subject, lesson, (int) daysLeft);
        String text = OPEN[i % OPEN.length] + " " + body + " " + CLOSE[i / (OPEN.length * BODY.length)];
        if (boss && Math.floorMod(n, 3) == 2) text = BOSS[Math.floorMod(n / 3, BOSS.length)] + " " + body;
        return text;
    }

    static String pick(String... options) {
        return options[new Random().nextInt(options.length)];
    }
}
