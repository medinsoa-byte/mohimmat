package com.mohimmat.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

public class Scheduler {

    static PendingIntent remindPi(Context c, String id) {
        Intent in = new Intent(c, ActionReceiver.class);
        in.setAction("com.mohimmat.app.REMIND");
        in.putExtra("id", id);
        return PendingIntent.getBroadcast(c, id.hashCode(), in,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static boolean allowed(JSONArray days, int dow) {
        if (days == null || days.length() == 0) return true;
        for (int i = 0; i < days.length(); i++) {
            if (days.optInt(i) == dow) return true;
        }
        return false;
    }

    static long next(String rem, JSONArray days) {
        String[] p = rem.split(":");
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(p[0]));
        c.set(Calendar.MINUTE, Integer.parseInt(p[1]));
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i < 9; i++) {
            if (c.getTimeInMillis() > System.currentTimeMillis() + 1000 && allowed(days, c.get(Calendar.DAY_OF_WEEK))) {
                return c.getTimeInMillis();
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return c.getTimeInMillis();
    }

    static void all(Context c) {
        try {
            AlarmManager am = c.getSystemService(AlarmManager.class);
            JSONArray tasks = Store.load(c).optJSONArray("tasks");
            for (int i = 0; i < tasks.length(); i++) {
                JSONObject t = tasks.optJSONObject(i);
                if (t == null) continue;
                String id = t.optString("id");
                PendingIntent pi = remindPi(c, id);
                String rem = t.optString("rem", "");
                boolean active = t.optString("arch", "").isEmpty();
                if (rem.isEmpty() || !active) {
                    am.cancel(pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(rem, t.optJSONArray("days")), pi);
                }
            }
            weekly(c);
        } catch (Exception ignored) {
        }
    }

    static void weekly(Context c) {
        try {
            Calendar t = Calendar.getInstance();
            t.set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY);
            t.set(Calendar.HOUR_OF_DAY, 20);
            t.set(Calendar.MINUTE, 0);
            t.set(Calendar.SECOND, 0);
            t.set(Calendar.MILLISECOND, 0);
            if (t.getTimeInMillis() <= System.currentTimeMillis()) t.add(Calendar.DAY_OF_MONTH, 7);
            Intent in = new Intent(c, ActionReceiver.class);
            in.setAction("com.mohimmat.app.WEEKLY");
            PendingIntent pi = PendingIntent.getBroadcast(c, 998, in,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = c.getSystemService(AlarmManager.class);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
        } catch (Exception ignored) {
        }
    }
}
