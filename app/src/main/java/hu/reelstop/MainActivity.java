package hu.reelstop;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences p = getSharedPreferences("app", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        TextView t = new TextView(this);
        t.setTextSize(17);
        t.setText("Kapcsold be a ReelStop szolgáltatást:\nKisegítő lehetőségek → Telepített alkalmazások → ReelStop.\n\n"
                + "A neked küldött videó megnézhető, a következőre görgetés visszadob.");
        box.addView(t);

        add(box, "Kisegítő beállítások megnyitása",
                () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add(box, "Diagnosztika be / ki", () -> {
            boolean on = !p.getBoolean("diag", false);
            p.edit().putBoolean("diag", on).putString("log", "").apply();
            toast(on ? "Diagnosztika bekapcsolva" : "Diagnosztika kikapcsolva");
        });
        add(box, "Napló másolása", () -> {
            ClipboardManager c = getSystemService(ClipboardManager.class);
            c.setPrimaryClip(ClipData.newPlainText("ReelStop", p.getString("log", "")));
            toast("Vágólapra másolva");
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);
    }

    private void add(LinearLayout box, String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setOnClickListener(v -> action.run());
        box.addView(btn);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
