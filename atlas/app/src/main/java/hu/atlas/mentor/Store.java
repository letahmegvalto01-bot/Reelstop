package hu.atlas.mentor;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Store {
    static final String[] SUBJECTS = {"Töri", "Angol"};
    static final String[][] DEFAULTS = {
        {"Az athéni demokrácia", "A római köztársaság és császárság", "A kereszténység kialakulása", "A feudális társadalom",
         "A középkori városok", "Az Árpád-kori államalapítás", "Az Aranybulla és a tatárjárás", "Károly Róbert és Nagy Lajos",
         "Hunyadi János és Mátyás", "A nagy földrajzi felfedezések", "A reformáció", "A három részre szakadt ország",
         "Rákóczi-szabadságharc", "Mária Terézia és II. József", "A felvilágosodás és a francia forradalom", "A reformkor",
         "1848–49", "A kiegyezés és a dualizmus", "Az első világháború", "Trianon", "A Horthy-korszak", "A totális diktatúrák",
         "A második világháború és a holokauszt", "A Rákosi-korszak", "1956", "A Kádár-korszak", "A hidegháború", "A rendszerváltás"},
        {"Present tenses", "Past tenses", "Present Perfect", "Future forms", "Conditionals", "Passive voice", "Reported speech",
         "Modal verbs", "Gerund és infinitive", "Relative clauses", "Informális e-mail", "Formális e-mail", "Véleménykifejtő szöveg",
         "Szóbeli: család és személyes témák", "Szóbeli: iskola és munka", "Szóbeli: életmód és egészség", "Szóbeli: szabadidő és kultúra",
         "Szóbeli: utazás", "Szóbeli: környezet", "Szóbeli: tudomány és technika", "Olvasott szöveg értése: próbafeladat",
         "Hallott szöveg értése: próbafeladat"}};

    static final class Lesson {
        String subject, name;
        boolean done;
        Lesson(String s, String n, boolean d) { subject = s; name = n; done = d; }
    }

    final SharedPreferences p;

    Store(Context c) {
        p = c.getSharedPreferences("atlas", Context.MODE_PRIVATE);
        if (!p.contains("start")) p.edit().putLong("start", today()).apply();
    }

    static long today() { return LocalDate.now().toEpochDay(); }

    int streak() { return Logic.current(p.getInt("streak", 0), p.getLong("last", -1), today()); }
    int best() { return p.getInt("best", 0); }
    boolean coveredToday() { return p.getLong("last", -1) >= today(); }

    void study(String note) {
        int s = Logic.study(p.getInt("streak", 0), p.getLong("last", -1), today());
        p.edit().putInt("streak", s).putLong("last", today()).putInt("best", Math.max(s, best())).apply();
        addChat(true, "Tanultam: " + note);
    }

    long excusable() { return Logic.excusable(p.getInt("streak", 0), p.getLong("last", -1), today()); }

    int excusesUsed() {
        int n = 0;
        for (String d : p.getString("excuses", "").split(",")) if (!d.isEmpty() && today() - Long.parseLong(d) < 30) n++;
        return n;
    }

    boolean excuse(String reason) {
        long day = excusable();
        if (day < 0 || excusesUsed() >= Logic.MAX_EXCUSES) return false;
        p.edit().putLong("last", day).putString("excuses", p.getString("excuses", "") + day + ",").apply();
        addChat(true, "Igazolás: " + reason);
        return true;
    }

    LocalDate exam(int subject) {
        return LocalDate.parse(p.getString("exam" + subject, subject == 0 ? "2027-05-05" : "2027-05-06"));
    }

    long daysLeft(int subject) { return Math.max(0, exam(subject).toEpochDay() - today()); }

    List<Lesson> lessons() {
        List<Lesson> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString("lessons", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Lesson(o.getString("s"), o.getString("n"), o.getBoolean("d")));
            }
        } catch (JSONException ignored) { }
        if (out.isEmpty())
            for (int s = 0; s < SUBJECTS.length; s++)
                for (String n : DEFAULTS[s]) out.add(new Lesson(SUBJECTS[s], n, false));
        return out;
    }

    void save(List<Lesson> list) {
        JSONArray a = new JSONArray();
        try {
            for (Lesson l : list) a.put(new JSONObject().put("s", l.subject).put("n", l.name).put("d", l.done));
        } catch (JSONException ignored) { }
        p.edit().putString("lessons", a.toString()).apply();
    }

    int behind(int subject) {
        int total = 0, done = 0;
        for (Lesson l : lessons()) if (l.subject.equals(SUBJECTS[subject])) { total++; if (l.done) done++; }
        return Math.max(0, Logic.expected(total, p.getLong("start", today()), exam(subject).toEpochDay(), today()) - done);
    }

    /** Az a tantárgy, amelyikben a legnagyobb az elmaradás (döntetlennél naponta váltakozik). */
    int focus() {
        int a = behind(0), b = behind(1);
        if (a == b) return (int) (today() % 2);
        return a > b ? 0 : 1;
    }

    String nextLesson(int subject) {
        for (Lesson l : lessons()) if (!l.done && l.subject.equals(SUBJECTS[subject])) return l.name;
        return "ismétlés";
    }

    String nextMessage() {
        int n = p.getInt("counter", 0), s = focus();
        p.edit().putInt("counter", n + 1).apply();
        return Logic.message(n, SUBJECTS[s], nextLesson(s), daysLeft(s), p.getBoolean("boss", true));
    }

    JSONArray chat() {
        try { return new JSONArray(p.getString("chat", "[]")); } catch (JSONException e) { return new JSONArray(); }
    }

    void addChat(boolean me, String text) {
        JSONArray a = chat();
        try { a.put(new JSONObject().put("me", me).put("t", text)); } catch (JSONException ignored) { }
        while (a.length() > 60) a.remove(0);
        p.edit().putString("chat", a.toString()).apply();
    }

    /** Ingyenes, internet nélküli válaszok. */
    String offlineReply(String text) {
        String t = text.toLowerCase();
        int s = t.contains("angol") ? 1 : t.contains("töri") ? 0 : focus();
        String next = SUBJECTS[s] + ": " + nextLesson(s);
        if (t.contains("fárad") || t.contains("nincs kedv") || t.contains("nem akar"))
            return Logic.pick("Érthető. Alku: 10 perc " + next + ". Utána eldöntöd, folytatod-e.",
                "A kedv gyakran a kezdés után érkezik. Nyisd ki ezt: " + next + ".");
        if (t.contains("streak")) return "Streak: " + streak() + " nap, rekord: " + best() + (coveredToday() ? ". Mára megvan." : ". Mára még hiányzik.");
        if (t.contains("vizsg") || t.contains("érettségi") || t.contains("mennyi"))
            return "Töri: " + daysLeft(0) + " nap, angol: " + daysLeft(1) + " nap.";
        if (t.contains("tanultam") || t.contains("kész") || t.contains("megvan"))
            return coveredToday() ? "Rögzítve van a mai nap. Szép munka." : "Szuper. Nyomd meg a „Tanultam ma” gombot, és írd le, mit vettél át.";
        if (t.contains("lecke") || t.contains("terv") || t.contains("mit ")) return "A következő: " + next + ". 25 perc, aztán 5 perc szünet.";
        return Logic.pick("Vettem. A következő lépés: " + next + ".",
            "Rendben. Kérdezd a tervet, a streaket vagy a vizsgáig hátralévő napokat.",
            "Itt vagyok. Mikor kezded ezt: " + next + "?");
    }
}
