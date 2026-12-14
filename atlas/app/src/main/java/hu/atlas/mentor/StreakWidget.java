package hu.atlas.mentor;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class StreakWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { refresh(c); }

    static void refresh(Context c) {
        Store s = new Store(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.streak, "🔥 " + s.streak());
        v.setTextViewText(R.id.status, (s.coveredToday() ? "Mára megvan ✓" : "Ma még vár a lecke")
            + "\n" + Math.min(s.daysLeft(0), s.daysLeft(1)) + " nap a vizsgáig");
        v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 30, new Intent(c, MainActivity.class),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, StreakWidget.class), v);
    }
}
