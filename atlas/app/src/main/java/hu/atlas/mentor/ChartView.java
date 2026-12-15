package hu.atlas.mentor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import java.util.List;

/** Egyszerű vonaldiagram 0–100%, szaggatás helyett halvány vonal a 60%-os (jeles) határnál. */
final class ChartView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Float> v;

    ChartView(Context c, List<Float> values) { super(c); v = values.subList(Math.max(0, values.size() - 20), values.size()); }

    @Override protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float left = 34 * d, right = getWidth() - 8 * d, top = 8 * d, bottom = getHeight() - 8 * d;
        p.setTextSize(11 * d);
        p.setStrokeWidth(d);
        for (int g : new int[]{0, 60, 100}) {
            float y = bottom - (bottom - top) * g / 100f;
            p.setColor(g == 60 ? Color.argb(140, 255, 181, 71) : Color.argb(60, 255, 255, 255));
            c.drawLine(left, y, right, y, p);
            p.setColor(Color.GRAY);
            c.drawText(g + "%", 0, y + 4 * d, p);
        }
        p.setColor(Color.rgb(53, 224, 255));
        p.setStrokeWidth(2 * d);
        float px = 0, py = 0;
        for (int i = 0; i < v.size(); i++) {
            float x = v.size() == 1 ? (left + right) / 2 : left + 4 * d + (right - left - 8 * d) * i / (v.size() - 1);
            float y = bottom - (bottom - top) * v.get(i) / 100f;
            if (i > 0) c.drawLine(px, py, x, y, p);
            c.drawCircle(x, y, 3 * d, p);
            px = x;
            py = y;
        }
    }
}
