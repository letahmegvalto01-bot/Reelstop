package hu.atlas.mentor;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import java.util.Calendar;

final class Notify {
    static final String KEY = "reply";
    static final int MESSAGE = 1, CALL = 2;
    static final String[] SLOTS = {"h1", "h2", "hc"};
    static final int[] DEFAULT_HOURS = {16, 20, 18};

    static void channels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("msg", "ATLAS üzenetek", NotificationManager.IMPORTANCE_HIGH));
        NotificationChannel call = new NotificationChannel("call", "ATLAS hívás", NotificationManager.IMPORTANCE_HIGH);
        call.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build());
        call.enableVibration(true);
        call.setVibrationPattern(new long[]{0, 800, 600, 800, 600});
        nm.createNotificationChannel(call);
    }

    static void schedule(Context c) {
        Store s = new Store(c);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        for (int i = 0; i < SLOTS.length; i++) {
            Calendar t = Calendar.getInstance();
            t.set(Calendar.HOUR_OF_DAY, s.p.getInt(SLOTS[i], DEFAULT_HOURS[i]));
            t.set(Calendar.MINUTE, 0);
            t.set(Calendar.SECOND, 0);
            if (t.getTimeInMillis() <= System.currentTimeMillis() + 60000) t.add(Calendar.DAY_OF_YEAR, 1);
            PendingIntent pi = PendingIntent.getBroadcast(c, i, new Intent(c, AlarmReceiver.class).putExtra("slot", i),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
        }
    }

    static void message(Context c, String text) {
        channels(c);
        PendingIntent open = PendingIntent.getActivity(c, 10, new Intent(c, MainActivity.class),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        int mutable = android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
        PendingIntent reply = PendingIntent.getBroadcast(c, 11, new Intent(c, AlarmReceiver.class).setAction(KEY),
            PendingIntent.FLAG_UPDATE_CURRENT | mutable);
        Notification.Action action = new Notification.Action.Builder(null, "Válaszolok", reply)
            .addRemoteInput(new RemoteInput.Builder(KEY).setLabel("Írj ATLAS-nak").build()).build();
        Notification n = new Notification.Builder(c, "msg").setSmallIcon(R.drawable.stat).setContentTitle("ATLAS")
            .setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
            .setContentIntent(open).addAction(action).setAutoCancel(true).build();
        c.getSystemService(NotificationManager.class).notify(MESSAGE, n);
    }

    static void call(Context c) {
        channels(c);
        PendingIntent full = PendingIntent.getActivity(c, 20,
            new Intent(c, CallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, "call").setSmallIcon(R.drawable.stat)
            .setContentTitle("ATLAS hív…").setContentText("Elmaradásban vagy. Vedd fel!")
            .setCategory(Notification.CATEGORY_CALL).setFullScreenIntent(full, true).setContentIntent(full)
            .setTimeoutAfter(45000).setAutoCancel(true).build();
        n.flags |= Notification.FLAG_INSISTENT;
        c.getSystemService(NotificationManager.class).notify(CALL, n);
    }
}
