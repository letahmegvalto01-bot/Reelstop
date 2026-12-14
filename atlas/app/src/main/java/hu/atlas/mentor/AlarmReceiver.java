package hu.atlas.mentor;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Store s = new Store(c);
        if (Notify.KEY.equals(i.getAction())) {
            Bundle b = RemoteInput.getResultsFromIntent(i);
            if (b == null) return;
            String text = String.valueOf(b.getCharSequence(Notify.KEY));
            s.addChat(true, text);
            String answer = s.offlineReply(text);
            s.addChat(false, answer);
            Notify.message(c, answer);
            return;
        }
        int slot = i.getIntExtra("slot", 0);
        if (slot == 2) {
            if (!s.coveredToday() && s.behind(0) + s.behind(1) > 0) Notify.call(c);
        } else if (!s.coveredToday()) {
            String text = s.nextMessage();
            if (slot == 1 && s.streak() > 0) text += " ⚠ " + s.streak() + " napos streak a tét.";
            s.addChat(false, text);
            Notify.message(c, text);
        }
        StreakWidget.refresh(c);
        Notify.schedule(c);
    }
}
