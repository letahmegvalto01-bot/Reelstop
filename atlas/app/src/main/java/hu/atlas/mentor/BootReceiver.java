package hu.atlas.mentor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Notify.schedule(c);
        StreakWidget.refresh(c);
    }
}
