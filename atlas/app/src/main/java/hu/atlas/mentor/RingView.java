package hu.atlas.mentor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** Forgó "reaktor" gyűrű a streak számmal. */
final class RingView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int streak;

    RingView(Context c, int streak) { super(c); this.streak = streak; }

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(x, y) * 0.9f;
        float spin = (System.currentTimeMillis() % 12000) * 0.03f;
        p.setStyle(Paint.Style.STROKE);
        for (int ring = 0; ring < 3; ring++) {
            float rr = r * (1 - ring * 0.14f);
            p.setStrokeWidth(ring == 1 ? r * 0.06f : r * 0.02f);
            p.setColor(ring == 1 ? Color.rgb(53, 224, 255) : Color.argb(120, 53, 224, 255));
            for (int i = 0; i < 3 + ring; i++) {
                float sweep = 360f / (3 + ring);
                c.drawArc(x - rr, y - rr, x + rr, y + rr, (ring % 2 == 0 ? spin : -spin) + i * sweep, sweep * 0.7f, false, p);
            }
        }
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(Color.rgb(255, 181, 71));
        p.setTextSize(r * 0.55f);
        p.setFakeBoldText(true);
        c.drawText(String.valueOf(streak), x, y + r * 0.12f, p);
        p.setFakeBoldText(false);
        p.setTextSize(r * 0.13f);
        p.setColor(Color.WHITE);
        c.drawText("NAPOS STREAK", x, y + r * 0.34f, p);
        postInvalidateDelayed(33);
    }
}
