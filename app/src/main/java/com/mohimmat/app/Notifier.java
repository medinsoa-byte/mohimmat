package com.mohimmat.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

public class Notifier {

    static void update(Context c) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            NotificationChannel ch = new NotificationChannel("tasks", c.getString(R.string.channel),
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            ch.setSound(null, null);
            ch.enableVibration(false);
            nm.createNotificationChannel(ch);

            JSONObject o = Store.load(c);
            JSONArray tasks = o.getJSONArray("tasks");
            String k = Store.today();

            if (tasks.length() == 0) {
                nm.cancel(1);
                return;
            }

            StringBuilder lines = new StringBuilder();
            int done = 0;
            for (int i = 0; i < tasks.length(); i++) {
                JSONObject t = tasks.getJSONObject(i);
                boolean d = Store.isDone(o, k, t.getString("id"));
                if (d) done++;
                if (i > 0) lines.append("\n");
                lines.append(d ? "✓ " : "○ ").append(t.getString("t"));
            }

            String text = done == tasks.length()
                    ? c.getString(R.string.all_done)
                    : c.getString(R.string.progress, done, tasks.length());

            Intent open = new Intent(c, MainActivity.class);
            PendingIntent openPi = PendingIntent.getActivity(c, 0, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b = new Notification.Builder(c, "tasks")
                    .setSmallIcon(R.drawable.ic_check)
                    .setContentTitle(c.getString(R.string.title))
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(lines.toString()))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(openPi);

            int added = 0;
            for (int i = 0; i < tasks.length() && added < 3; i++) {
                JSONObject t = tasks.getJSONObject(i);
                String id = t.getString("id");
                if (Store.isDone(o, k, id)) continue;
                Intent in = new Intent(c, ActionReceiver.class);
                in.setAction("com.mohimmat.app.DONE");
                in.putExtra("id", id);
                PendingIntent pi = PendingIntent.getBroadcast(c, id.hashCode(), in,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                b.addAction(R.drawable.ic_check, c.getString(R.string.done_action, t.getString("t")), pi);
                added++;
            }

            nm.notify(1, b.build());
            scheduleMidnight(c);
        } catch (Exception ignored) {
        }
    }

    static void scheduleMidnight(Context c) {
        try {
            Calendar m = Calendar.getInstance();
            m.add(Calendar.DAY_OF_MONTH, 1);
            m.set(Calendar.HOUR_OF_DAY, 0);
            m.set(Calendar.MINUTE, 1);
            m.set(Calendar.SECOND, 0);
            m.set(Calendar.MILLISECOND, 0);
            Intent in = new Intent(c, ActionReceiver.class);
            in.setAction("com.mohimmat.app.REFRESH");
            PendingIntent pi = PendingIntent.getBroadcast(c, 999, in,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = c.getSystemService(AlarmManager.class);
            am.set(AlarmManager.RTC, m.getTimeInMillis(), pi);
        } catch (Exception ignored) {
        }
    }
}
