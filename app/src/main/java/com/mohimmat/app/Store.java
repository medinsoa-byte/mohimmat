package com.mohimmat.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

public class Store {

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("d", Context.MODE_PRIVATE);
    }

    static JSONObject load(Context c) {
        JSONObject o = null;
        try {
            String s = sp(c).getString("data", null);
            if (s != null) o = new JSONObject(s);
        } catch (Exception e) {
            o = null;
        }
        if (o == null) {
            o = new JSONObject();
            try {
                JSONArray t = new JSONArray();
                t.put(new JSONObject().put("id", "t1").put("t", c.getString(R.string.default_task)));
                o.put("tasks", t);
            } catch (Exception ignored) {
            }
        }
        try {
            if (o.optJSONArray("tasks") == null) o.put("tasks", new JSONArray());
            if (o.optJSONObject("done") == null) o.put("done", new JSONObject());
        } catch (Exception ignored) {
        }
        return o;
    }

    static void save(Context c, JSONObject o) {
        sp(c).edit().putString("data", o.toString()).apply();
    }

    static String key(Calendar cal) {
        return String.format(Locale.US, "%04d-%02d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    static String today() {
        return key(Calendar.getInstance());
    }

    static boolean has(JSONArray a, String id) {
        if (a == null) return false;
        for (int i = 0; i < a.length(); i++) {
            if (id.equals(a.optString(i))) return true;
        }
        return false;
    }

    static boolean isDone(JSONObject o, String day, String id) {
        return has(o.optJSONObject("done").optJSONArray(day), id);
    }

    static int countDone(JSONObject o, String day) {
        JSONArray tasks = o.optJSONArray("tasks");
        int n = 0;
        for (int i = 0; i < tasks.length(); i++) {
            if (isDone(o, day, tasks.optJSONObject(i).optString("id"))) n++;
        }
        return n;
    }

    static void setDone(Context c, String id, boolean done) {
        try {
            JSONObject o = load(c);
            String k = today();
            JSONObject d = o.getJSONObject("done");
            JSONArray old = d.optJSONArray(k);
            JSONArray neu = new JSONArray();
            if (old != null) {
                for (int i = 0; i < old.length(); i++) {
                    if (!id.equals(old.optString(i))) neu.put(old.optString(i));
                }
            }
            if (done) neu.put(id);
            d.put(k, neu);
            save(c, o);
        } catch (Exception ignored) {
        }
    }

    static void toggle(Context c, String id) {
        JSONObject o = load(c);
        setDone(c, id, !isDone(o, today(), id));
    }

    static void addTask(Context c, String name) {
        try {
            JSONObject o = load(c);
            o.getJSONArray("tasks").put(new JSONObject().put("id", "t" + System.currentTimeMillis()).put("t", name));
            save(c, o);
        } catch (Exception ignored) {
        }
    }

    static void deleteTask(Context c, String id) {
        try {
            JSONObject o = load(c);
            JSONArray old = o.getJSONArray("tasks");
            JSONArray neu = new JSONArray();
            for (int i = 0; i < old.length(); i++) {
                if (!id.equals(old.getJSONObject(i).optString("id"))) neu.put(old.getJSONObject(i));
            }
            o.put("tasks", neu);
            save(c, o);
        } catch (Exception ignored) {
        }
    }
}
