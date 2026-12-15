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

    static final class Result {
        int cat;
        long day;
        float points;
        Result(int c, long d, float p) { cat = c; day = d; points = p; }
        float percent() { return Logic.percent(points, cat); }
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

    /** A mai nap teljesítve (eredmény vagy átnézett témakör). */
    void checkIn() {
        int s = Logic.study(p.getInt("streak", 0), p.getLong("last", -1), today());
        p.edit().putInt("streak", s).putLong("last", today()).putInt("best", Math.max(s, best())).apply();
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

    /** Összes eddigi eredmény, dátum szerint növekvően. */
    List<Result> results() {
        List<Result> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString("results", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Result(o.getInt("c"), o.getLong("d"), (float) o.getDouble("p")));
            }
        } catch (JSONException ignored) { }
        out.sort((x, y) -> Long.compare(x.day, y.day));
        return out;
    }

    void saveResults(List<Result> list) {
        JSONArray a = new JSONArray();
        try {
            for (Result r : list) a.put(new JSONObject().put("c", r.cat).put("d", r.day).put("p", (double) r.points));
        } catch (JSONException ignored) { }
        p.edit().putString("results", a.toString()).apply();
    }

    void addResult(Result r) {
        List<Result> list = results();
        list.add(r);
        saveResults(list);
        if (r.day == today()) checkIn();
    }

    List<Float> percents(int cat) {
        List<Float> out = new ArrayList<>();
        for (Result r : results()) if (r.cat == cat) out.add(r.percent());
        return out;
    }

    static float average(List<Float> v) {
        float sum = 0;
        for (float x : v) sum += x;
        return v.isEmpty() ? Float.NaN : sum / v.size();
    }

    /** A leggyengébb (vagy még nem mért) kategória. */
    int weakest() {
        int best = 0;
        float low = Float.MAX_VALUE;
        for (int c = 0; c < Logic.CATS.length; c++) {
            List<Float> v = percents(c);
            float a = v.isEmpty() ? -1 : average(v.subList(Math.max(0, v.size() - 3), v.size()));
            if (a < low) { low = a; best = c; }
        }
        return best;
    }

    /** Elmaradás: tegnap kimaradt, vagy egy hete nem volt eredmény. */
    boolean behind() {
        long start = p.getLong("start", today()), last = p.getLong("last", -1);
        if (today() == start) return false;
        if (last < today() - 1) return true;
        List<Result> r = results();
        long lastResult = r.isEmpty() ? start : r.get(r.size() - 1).day;
        return today() - lastResult >= 7;
    }

    LocalDate exam(int subject) {
        return LocalDate.parse(p.getString("exam" + subject, subject == 0 ? "2027-05-05" : "2027-05-06"));
    }

    long daysLeft(int subject) { return Math.max(0, exam(subject).toEpochDay() - today()); }

    String topic(int subject) {
        String[] t = Logic.TOPICS[subject];
        return t[Math.floorMod(p.getInt("topic" + subject, 0), t.length)];
    }

    void reviewed(int subject) {
        addChat(true, "Átnéztem: " + topic(subject));
        p.edit().putInt("topic" + subject, p.getInt("topic" + subject, 0) + 1).apply();
        checkIn();
    }

    String nextMessage() {
        int n = p.getInt("counter", 0), cat = n % 2 == 0 ? weakest() : (n / 2) % 4;
        int s = cat / 2;
        p.edit().putInt("counter", n + 1).apply();
        return Logic.message(n, Logic.CATS[cat], topic(s), daysLeft(s), p.getBoolean("boss", true));
    }

    String analysis() {
        StringBuilder out = new StringBuilder();
        for (int c = 0; c < Logic.CATS.length; c++) {
            List<Float> v = percents(c);
            if (v.isEmpty()) { out.append(Logic.CATS[c]).append(": még nincs adat\n\n"); continue; }
            float top = 0;
            for (float x : v) top = Math.max(top, x);
            float last = v.get(v.size() - 1), t = Logic.trend(v);
            out.append(Logic.CATS[c]).append(" (").append(v.size()).append(" db)\nUtolsó ").append(Math.round(last))
               .append("%, átlag ").append(Math.round(average(v))).append("%, legjobb ").append(Math.round(top)).append("%");
            if (!Float.isNaN(t)) out.append("\n").append(t > 3 ? "Javul (+" + Math.round(t) + " pontszázalék)"
                : t < -3 ? "Romlik (" + Math.round(t) + " pontszázalék)" : "Stagnál");
            out.append("\n\n");
        }
        for (int s = 0; s < 2; s++) {
            List<Float> a = percents(s * 2), b = percents(s * 2 + 1);
            if (a.isEmpty() || b.isEmpty()) continue;
            float w = Logic.written(s, average(a.subList(Math.max(0, a.size() - 3), a.size())),
                average(b.subList(Math.max(0, b.size() - 3), b.size())));
            out.append(SUBJECTS[s]).append(" írásbeli becslés: ").append(Math.round(w)).append("% (ez a sáv: ")
               .append(Logic.grade(w)).append("-ös)\n");
        }
        if (!results().isEmpty()) out.append("\nMost erre figyelj: ").append(Logic.CATS[weakest()]);
        return out.toString().trim();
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
        int s = t.contains("angol") ? 1 : t.contains("töri") ? 0 : weakest() / 2;
        if (t.contains("fárad") || t.contains("nincs kedv") || t.contains("nem akar"))
            return Logic.pick("Érthető. Alku: 10 perc ebből: " + topic(s) + ". Utána eldöntöd, folytatod-e.",
                "A kedv gyakran a kezdés után érkezik. Nyisd ki ezt: " + topic(s) + ".");
        if (t.contains("streak")) return "Streak: " + streak() + " nap, rekord: " + best() + (coveredToday() ? ". Mára megvan." : ". Mára még hiányzik.");
        if (t.contains("eredm") || t.contains("elemz") || t.contains("százalék")) return analysis();
        if (t.contains("vizsg") || t.contains("érettségi") || t.contains("mennyi"))
            return "Töri: " + daysLeft(0) + " nap, angol: " + daysLeft(1) + " nap.";
        if (t.contains("átnéz") || t.contains("tanultam") || t.contains("kész") || t.contains("megvan"))
            return coveredToday() ? "Rögzítve van a mai nap. Szép munka." : "Szuper. Rögzítsd a Központban: eredmény vagy „Átnéztem”, különben nem számít a streakbe.";
        return Logic.pick("Vettem. Mai témakör: " + topic(s) + ".",
            "Rendben. Kérdezd az eredményeidet, a streaket vagy a vizsgáig hátralévő napokat.",
            "Itt vagyok. Mikor jön a következő eredmény ebből: " + Logic.CATS[weakest()] + "?");
    }
}
