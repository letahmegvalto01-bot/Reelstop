package hu.atlas.mentor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.time.LocalDate;
import java.util.List;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int CYAN = Color.rgb(53, 224, 255), AMBER = Color.rgb(255, 181, 71),
        TEXT = Color.rgb(232, 241, 255), PANEL = Color.rgb(17, 26, 41), BG = Color.rgb(7, 11, 18);
    private static final String[] TABS = {"Központ", "Eredmények", "ATLAS", "Beállítás"};
    private Store s;
    private LinearLayout content, bar;
    private ScrollView scroll;
    private int tab;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Store(this);
        LinearLayout root = column();
        root.setBackgroundColor(BG);
        TextView head = text("ATLAS MENTOR PROGRAM", 16, CYAN);
        head.setLetterSpacing(0.2f);
        head.setPadding(dp(16), dp(16), dp(16), dp(8));
        root.addView(head);
        scroll = new ScrollView(this);
        content = column();
        content.setPadding(dp(16), dp(8), dp(16), dp(16));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        bar = new LinearLayout(this);
        root.addView(bar);
        setContentView(root);
        if (b != null) tab = b.getInt("tab");
        Notify.channels(this);
        Notify.schedule(this);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("tab", tab); }

    @Override protected void onResume() { super.onResume(); render(); }

    private void render() {
        content.removeAllViews();
        bar.removeAllViews();
        for (int i = 0; i < TABS.length; i++) {
            final int n = i;
            TextView t = text(TABS[i], 14, i == tab ? CYAN : Color.GRAY);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(16), 0, dp(16));
            t.setOnClickListener(v -> { tab = n; render(); scroll.scrollTo(0, 0); });
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        if (tab == 0) home(); else if (tab == 1) results(); else if (tab == 2) chat(); else settings();
        StreakWidget.refresh(this);
    }

    private void home() {
        content.addView(new RingView(this, s.streak()), new LinearLayout.LayoutParams(-1, dp(220)));
        String status = s.coveredToday() ? "A mai nap biztosítva ✓" : "A mai nap még nyitott";
        if (s.excusable() == Store.today() - 1) status = "⚠ Tegnap kimaradt! Igazold ma, különben elvész a streak.";
        TextView st = text(status + "\nRekord: " + s.best() + " nap\nTöri: " + s.daysLeft(0) + " nap · Angol: " + s.daysLeft(1) + " nap",
            15, s.coveredToday() ? CYAN : AMBER);
        st.setGravity(Gravity.CENTER);
        content.addView(st);
        card("Mai kérés: egy eredmény ebből\n" + Logic.CATS[s.weakest()], AMBER);
        button("+ Pont és százalék beírása", () -> guard(() -> addResult(s.weakest())));
        for (int i = 0; i < 2; i++) {
            final int subject = i;
            button("✓ Átnéztem (" + Store.SUBJECTS[i] + "): " + s.topic(i), () -> guard(() -> {
                s.reviewed(subject);
                toast("Elmentve. Streak: " + s.streak() + " nap");
                render();
            }));
        }
        if (s.excusable() >= 0) button("Nyomós okom van (" + (Logic.MAX_EXCUSES - s.excusesUsed()) + " igazolás maradt)", this::excuse);
    }

    /** Ha a tegnap még igazolható, előbb rákérdez, hogy ne vesszen el véletlenül a streak. */
    private void guard(Runnable action) {
        if (s.excusable() != Store.today() - 1) { action.run(); return; }
        new AlertDialog.Builder(this).setTitle("Tegnap kimaradt")
            .setMessage("Ha volt nyomós okod, előbb igazold. Ha most folytatod, a streak 1-ről indul.")
            .setPositiveButton("Igazolom", (d, w) -> excuse())
            .setNegativeButton("Nem volt okom", (d, w) -> action.run()).show();
    }

    private void addResult(int preset) {
        LinearLayout form = column();
        form.setPadding(dp(20), dp(8), dp(20), 0);
        Spinner cat = new Spinner(this);
        cat.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Logic.CATS));
        cat.setSelection(preset);
        EditText points = input("", ""), percent = input("Százalék", "");
        int decimal = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
        points.setInputType(decimal);
        percent.setInputType(decimal);
        final long[] day = {Store.today()};
        TextView date = text("Dátum: " + LocalDate.ofEpochDay(day[0]) + " (módosítás)", 15, CYAN);
        date.setPadding(0, dp(12), 0, dp(12));
        date.setOnClickListener(v -> {
            LocalDate now = LocalDate.ofEpochDay(day[0]);
            DatePickerDialog picker = new DatePickerDialog(this, (x, y, m, d) -> {
                day[0] = LocalDate.of(y, m + 1, d).toEpochDay();
                date.setText("Dátum: " + LocalDate.ofEpochDay(day[0]) + " (módosítás)");
            }, now.getYear(), now.getMonthValue() - 1, now.getDayOfMonth());
            picker.getDatePicker().setMaxDate(System.currentTimeMillis());
            picker.show();
        });
        // a két mező egymásból számolódik
        points.addTextChangedListener(sync(points, percent, () -> Logic.percent(number(points), cat.getSelectedItemPosition())));
        percent.addTextChangedListener(sync(percent, points, () -> Logic.points(number(percent), cat.getSelectedItemPosition())));
        cat.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> a, View v, int pos, long id) {
                points.setHint("Pont (max. " + Logic.MAX[pos] + ")");
                float x = number(points);
                percent.setText(Float.isNaN(x) ? "" : format(Logic.percent(x, pos)));
            }
            @Override public void onNothingSelected(AdapterView<?> a) { }
        });
        form.addView(cat);
        form.addView(points);
        form.addView(percent);
        form.addView(date);
        new AlertDialog.Builder(this).setTitle("Új eredmény").setView(form).setPositiveButton("Mentés", (d, w) -> {
            int c = cat.getSelectedItemPosition();
            float x = number(points);
            if (!(x >= 0 && x <= Logic.MAX[c])) { toast("A pont 0 és " + Logic.MAX[c] + " között lehet. Nem mentettem."); return; }
            s.addResult(new Store.Result(c, day[0], x));
            getSystemService(NotificationManager.class).cancel(Notify.MESSAGE);
            toast("Elmentve: " + Math.round(Logic.percent(x, c)) + "%");
            render();
        }).setNegativeButton("Mégse", null).show();
    }

    private interface Value { float get(); }

    private TextWatcher sync(EditText from, EditText to, Value value) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void afterTextChanged(Editable e) {
                if (!from.hasFocus()) return; // csak a kézzel írt mező írja a másikat
                float x = value.get();
                to.setText(Float.isNaN(x) ? "" : format(x));
            }
        };
    }

    private static float number(EditText e) {
        try { return Float.parseFloat(e.getText().toString().replace(',', '.')); }
        catch (NumberFormatException x) { return Float.NaN; }
    }

    private static String format(float x) {
        float r = Math.round(x * 10) / 10f;
        return r == (int) r ? String.valueOf((int) r) : String.valueOf(r);
    }

    private void results() {
        button("+ Eredmény hozzáadása", () -> addResult(s.weakest()));
        card(s.analysis(), TEXT);
        List<Store.Result> list = s.results();
        for (int c = 0; c < Logic.CATS.length; c++) {
            List<Float> v = s.percents(c);
            if (v.isEmpty()) continue;
            card(Logic.CATS[c], CYAN);
            content.addView(new ChartView(this, v), new LinearLayout.LayoutParams(-1, dp(140)));
        }
        if (list.isEmpty()) return;
        content.addView(text("\nÖsszes eredmény (koppints a törléshez)", 16, CYAN));
        for (int i = list.size() - 1; i >= 0; i--) {
            final Store.Result r = list.get(i);
            final int index = i;
            TextView row = card(LocalDate.ofEpochDay(r.day) + " · " + Logic.CATS[r.cat] + "\n" + format(r.points) + " / "
                + Logic.MAX[r.cat] + " pont · " + Math.round(r.percent()) + "%", TEXT);
            row.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Törlöd ezt az eredményt?")
                .setPositiveButton("Törlés", (d, w) -> { list.remove(index); s.saveResults(list); render(); })
                .setNegativeButton("Mégse", null).show());
        }
    }

    private void excuse() {
        String[] reasons = {"Betegség", "Családi esemény vagy gond", "Vészhelyzet", "Kötelező iskolai program vagy munka"};
        new AlertDialog.Builder(this).setTitle("Mi volt az ok?").setItems(reasons, (d, which) -> {
            EditText in = input("Írd le röviden (min. 15 karakter)", "");
            new AlertDialog.Builder(this).setTitle(reasons[which]).setView(in).setPositiveButton("Igazolom", (d2, w) -> {
                String why = in.getText().toString().trim();
                if (why.length() < 15) toast("Ennél többet kérek.");
                else if (s.excuse(reasons[which] + ": " + why)) {
                    s.addChat(false, "Elfogadva. A streak megmarad. Vigyázz magadra!");
                    render();
                } else toast("Elfogyott a 30 napos igazoláskeret.");
            }).setNegativeButton("Mégse", null).show();
        }).show();
    }

    private void chat() {
        if (s.chat().length() == 0) s.addChat(false, "ATLAS online. Kérdezz a tervről, a streakről vagy a vizsgákról.");
        for (int i = 0; i < s.chat().length(); i++) {
            JSONObject m = s.chat().optJSONObject(i);
            boolean me = m.optBoolean("me");
            TextView t = card(m.optString("t"), me ? CYAN : TEXT);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) t.getLayoutParams();
            lp.setMargins(me ? dp(48) : 0, dp(4), me ? 0 : dp(48), dp(4));
        }
        EditText in = input("Üzenet ATLAS-nak", "");
        content.addView(in);
        button("Küldés", () -> {
            String q = in.getText().toString().trim();
            if (q.isEmpty()) return;
            s.addChat(true, q);
            if (s.p.getString("key", "").isEmpty()) {
                s.addChat(false, s.offlineReply(q));
                render();
                toBottom();
                return;
            }
            render();
            toBottom();
            new Thread(() -> {
                String a;
                try { a = Ai.ask(s); }
                catch (Exception e) { a = "Az AI most nem elérhető (" + e.getMessage() + "). " + s.offlineReply(q); }
                final String answer = a;
                runOnUiThread(() -> {
                    s.addChat(false, answer);
                    if (tab == 2 && !isDestroyed()) { render(); toBottom(); }
                });
            }).start();
        });
        toBottom();
    }

    private void toBottom() { scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN)); }

    private void settings() {
        String[] names = {"Első üzenet", "Második üzenet", "Hívás, ha elmaradtál"};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            int h = s.p.getInt(Notify.SLOTS[i], Notify.DEFAULT_HOURS[i]);
            button(names[i] + ": " + h + ":00", () -> {
                String[] hours = new String[18];
                for (int k = 0; k < 18; k++) hours[k] = (k + 6) + ":00";
                new AlertDialog.Builder(this).setTitle(names[n]).setItems(hours, (d, k) -> {
                    s.p.edit().putInt(Notify.SLOTS[n], k + 6).apply();
                    Notify.schedule(this);
                    render();
                }).show();
            });
        }
        for (int i = 0; i < 2; i++) {
            final int n = i;
            LocalDate e = s.exam(i);
            button(Store.SUBJECTS[i] + " vizsga: " + e, () -> new DatePickerDialog(this, (v, y, m, d) -> {
                s.p.edit().putString("exam" + n, LocalDate.of(y, m + 1, d).toString()).apply();
                render();
            }, e.getYear(), e.getMonthValue() - 1, e.getDayOfMonth()).show());
        }
        Switch boss = new Switch(this);
        boss.setText("A Főnök beszólásai");
        boss.setTextColor(TEXT);
        boss.setChecked(s.p.getBoolean("boss", true));
        boss.setOnCheckedChangeListener((v, on) -> s.p.edit().putBoolean("boss", on).apply());
        content.addView(boss);
        button("Teszt értesítés", () -> Notify.message(this, s.nextMessage()));
        button("Teszt hívás", () -> {
            Notify.call(this);
            startActivity(new Intent(this, CallActivity.class));
        });
        if (Build.VERSION.SDK_INT >= 34 && !getSystemService(NotificationManager.class).canUseFullScreenIntent())
            button("Teljes képernyős hívás engedélyezése", () -> startActivity(
                new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName()))));

        content.addView(text("\nSaját AI kulcs (nem kötelező)\nClaude kulcsnál elég a kulcs. Más, OpenAI-kompatibilis szolgáltatónál add meg a címet és a modellt is. A kérés díjas lehet.", 14, AMBER));
        EditText key = input("API kulcs", s.p.getString("key", ""));
        key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText base = input("Szolgáltató címe (https://…/v1)", s.p.getString("base", "https://api.openai.com/v1"));
        EditText model = input("Modell neve", s.p.getString("model", ""));
        content.addView(key);
        content.addView(base);
        content.addView(model);
        button("Mentés", () -> {
            s.p.edit().putString("key", key.getText().toString().trim()).putString("base", base.getText().toString().trim())
                .putString("model", model.getText().toString().trim()).apply();
            toast("Elmentve.");
        });
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private GradientDrawable shape(int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(10));
        g.setStroke(dp(1), Color.argb(90, 53, 224, 255));
        return g;
    }

    private TextView card(String s, int color) {
        TextView t = text(s, 15, color);
        t.setBackground(shape(PANEL));
        t.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        content.addView(t, lp);
        return t;
    }

    private void button(String label, Runnable action) {
        TextView t = card(label, CYAN);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(v -> action.run());
    }

    private EditText input(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(TEXT);
        e.setHintTextColor(Color.GRAY);
        return e;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
