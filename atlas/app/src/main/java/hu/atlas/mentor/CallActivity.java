package hu.atlas.mentor;

import android.app.Activity;
import android.app.NotificationManager;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class CallActivity extends Activity {
    private TextToSpeech tts;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store s = new Store(this);
        int cat = s.weakest(), f = cat / 2;
        String speech = "Szia, itt ATLAS. " + (s.coveredToday() ? "" : "Ma még nem jelentkeztél. ")
            + "Várok egy eredményt ebből: " + Logic.CATS[cat] + ". Vagy nézd át ezt a témakört: " + s.topic(f)
            + ". Még " + s.daysLeft(f) + " nap a vizsgáig.";

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(60, 60, 60, 60);
        root.setBackgroundColor(Color.rgb(7, 11, 18));
        TextView title = new TextView(this);
        title.setText("◎\nATLAS\nbejövő hívás…");
        title.setTextSize(34);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Color.rgb(53, 224, 255));
        root.addView(title);
        TextView body = new TextView(this);
        body.setTextSize(18);
        body.setGravity(Gravity.CENTER);
        body.setPadding(0, 40, 0, 60);
        root.addView(body);
        Button accept = new Button(this);
        accept.setText("Felveszem");
        root.addView(accept);
        Button decline = new Button(this);
        decline.setText("Leteszem");
        root.addView(decline);
        setContentView(root);

        accept.setOnClickListener(v -> {
            stopRing();
            accept.setEnabled(false);
            title.setText("◎\nATLAS\nvonalban");
            body.setText(speech);
            tts = new TextToSpeech(this, status -> {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setLanguage(new Locale("hu", "HU"));
                    tts.speak(speech, TextToSpeech.QUEUE_FLUSH, null, "call");
                }
            });
        });
        decline.setOnClickListener(v -> { stopRing(); finish(); });
    }

    private void stopRing() { getSystemService(NotificationManager.class).cancel(Notify.CALL); }

    @Override protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
