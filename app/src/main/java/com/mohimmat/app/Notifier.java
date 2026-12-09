package com.mohimmat.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Notifier {

    static int remindId(String id) {
        return 100 + Math.abs(id.hashCode() % 100000);
    }

    static void channels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel("tasks", c.getString(R.string.channel),
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        ch.setSound(null, null);
        ch.enableVibration(false);
        nm.createNotificationChannel(ch);
        NotificationChannel r = new NotificationChannel("remind", c.getString(R.string.remind_channel),
                NotificationManager.IMPORTANCE_HIGH);
        r.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(r);
        NotificationChannel w = new NotificationChannel("report", c.getString(R.string.report_channel),
                NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(w);
    }

    static PendingIntent donePi(Context c, String id) {
        Intent in = new Intent(c, ActionReceiver.class);
        in.setAction("com.mohimmat.app.DONE");
        in.putExtra("id", id);
        return PendingIntent.getBroadcast(c, id.hashCode(), in,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent openPi(Context c) {
        return PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void update(Context c) {
        post(c);
        TaskWidget.refresh(c);
        Scheduler.all(c);
    }

    /** Ongoing notification: shows only the tasks that are NOT done yet; disappears when all are done. */
    static void post(Context c) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            channels(c);

            JSONObject o = Store.load(c);
            String k = Store.today();
            List<JSONObject> due = Store.dueOn(o, k);
            List<JSONObject> left = new ArrayList<>();
            for (JSONObject t : due) {
                if (!Store.isDone(o, k, t.getString("id"))) left.add(t);
            }

            if (left.isEmpty()) {
                nm.cancel(1);
                scheduleDayStart(c);
                return;
            }

            StringBuilder lines = new StringBuilder();
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < left.size(); i++) {
                String n = left.get(i).getString("t");
                if (i > 0) {
                    lines.append("\n");
                    names.append("، ");
                }
                lines.append("○ ").append(n);
                names.append(n);
            }

            int done = due.size() - left.size();
            Notification.Builder b = new Notification.Builder(c, "tasks")
                    .setSmallIcon(R.drawable.ic_check)
                    .setContentTitle(c.getString(R.string.title) + " · " + c.getString(R.string.progress, done, due.size()))
                    .setContentText(names.toString())
                    .setStyle(new Notification.BigTextStyle().bigText(lines.toString()))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(openPi(c));

            for (int i = 0; i < left.size() && i < 3; i++) {
                JSONObject t = left.get(i);
                b.addAction(R.drawable.ic_check, c.getString(R.string.done_action, t.getString("t")), donePi(c, t.getString("id")));
            }

            nm.notify(1, b.build());
            scheduleDayStart(c);
        } catch (Exception ignored) {
        }
    }

    static void remind(Context c, JSONObject t) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            channels(c);
            String id = t.getString("id");
            Notification.Builder b = new Notification.Builder(c, "remind")
                    .setSmallIcon(R.drawable.ic_check)
                    .setContentTitle(t.getString("t"))
                    .setContentText(c.getString(R.string.remind_text))
                    .setAutoCancel(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(openPi(c))
                    .addAction(R.drawable.ic_check, c.getString(R.string.done_action, t.getString("t")), donePi(c, id));
            nm.notify(remindId(id), b.build());
        } catch (Exception ignored) {
        }
    }

    static void weekly(Context c) {
        try {
            JSONObject o = Store.load(c);
            Calendar d = Store.todayCal();
            int fullDays = 0, daysWithTasks = 0, done = 0, due = 0;
            for (int i = 0; i < 7; i++) {
                String k = Store.key(d);
                int nd = Store.countDue(o, k);
                if (nd > 0) {
                    daysWithTasks++;
                    int dn = Store.countDone(o, k);
                    done += dn;
                    due += nd;
                    if (dn == nd) fullDays++;
                }
                d.add(Calendar.DAY_OF_MONTH, -1);
            }
            if (due == 0) return;
            int rate = Math.round(100f * done / due);
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            channels(c);
            String text = c.getString(R.string.weekly_text, fullDays, daysWithTasks, rate, Store.streak(o));
            Notification.Builder b = new Notification.Builder(c, "report")
                    .setSmallIcon(R.drawable.ic_check)
                    .setContentTitle(c.getString(R.string.weekly_title))
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setAutoCancel(true)
                    .setContentIntent(openPi(c));
            nm.notify(2, b.build());
        } catch (Exception ignored) {
        }
    }

    /** Wake up just after 6 AM so every task shows again for the new day. */
    static void scheduleDayStart(Context c) {
        try {
            Calendar m = Calendar.getInstance();
            m.set(Calendar.HOUR_OF_DAY, Store.DAY_START_HOUR);
            m.set(Calendar.MINUTE, 1);
            m.set(Calendar.SECOND, 0);
            m.set(Calendar.MILLISECOND, 0);
            if (m.getTimeInMillis() <= System.currentTimeMillis()) m.add(Calendar.DAY_OF_MONTH, 1);
            Intent in = new Intent(c, ActionReceiver.class);
            in.setAction("com.mohimmat.app.REFRESH");
            PendingIntent pi = PendingIntent.getBroadcast(c, 999, in,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = c.getSystemService(AlarmManager.class);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, m.getTimeInMillis(), pi);
        } catch (Exception ignored) {
        }
    }
}
