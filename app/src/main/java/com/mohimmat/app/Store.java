package com.mohimmat.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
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
            if (o.optJSONObject("notes") == null) o.put("notes", new JSONObject());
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

    /** The "day" starts at 6 AM: before that, we are still in the previous day. */
    static final int DAY_START_HOUR = 6;

    static Calendar todayCal() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.HOUR_OF_DAY, -DAY_START_HOUR);
        return c;
    }

    static String today() {
        return key(todayCal());
    }

    static Calendar parse(String k) {
        String[] p = k.split("-");
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0);
        return c;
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

    /** Is the task expected on this date (not archived, already created, right weekday)? */
    static boolean due(JSONObject t, String k) {
        String cr = t.optString("cr", "");
        if (!cr.isEmpty() && k.compareTo(cr) < 0) return false;
        String ar = t.optString("arch", "");
        if (!ar.isEmpty() && k.compareTo(ar) >= 0) return false;
        JSONArray d = t.optJSONArray("days");
        if (d != null && d.length() > 0) {
            int dow = parse(k).get(Calendar.DAY_OF_WEEK);
            boolean ok = false;
            for (int i = 0; i < d.length(); i++) {
                if (d.optInt(i) == dow) ok = true;
            }
            if (!ok) return false;
        }
        return true;
    }

    static List<JSONObject> dueOn(JSONObject o, String k) {
        List<JSONObject> r = new ArrayList<>();
        JSONArray tasks = o.optJSONArray("tasks");
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject t = tasks.optJSONObject(i);
            if (t != null && due(t, k)) r.add(t);
        }
        return r;
    }

    static int countDue(JSONObject o, String k) {
        return dueOn(o, k).size();
    }

    static int countDone(JSONObject o, String k) {
        int n = 0;
        for (JSONObject t : dueOn(o, k)) {
            if (isDone(o, k, t.optString("id"))) n++;
        }
        return n;
    }

    static boolean full(JSONObject o, String k) {
        int d = countDue(o, k);
        return d > 0 && countDone(o, k) == d;
    }

    static int streak(JSONObject o) {
        int n = 0;
        Calendar d = todayCal();
        if (full(o, key(d))) n++;
        for (int i = 0; i < 400; i++) {
            d.add(Calendar.DAY_OF_MONTH, -1);
            String k = key(d);
            if (countDue(o, k) == 0) continue;
            if (full(o, k)) n++;
            else break;
        }
        return n;
    }

    static List<JSONObject> archived(JSONObject o) {
        List<JSONObject> r = new ArrayList<>();
        JSONArray tasks = o.optJSONArray("tasks");
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject t = tasks.optJSONObject(i);
            if (t != null && !t.optString("arch", "").isEmpty()) r.add(t);
        }
        return r;
    }

    static JSONObject find(JSONObject o, String id) {
        JSONArray tasks = o.optJSONArray("tasks");
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject t = tasks.optJSONObject(i);
            if (t != null && id.equals(t.optString("id"))) return t;
        }
        return null;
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

    static void addTask(Context c, String name, String rem, JSONArray days) {
        try {
            JSONObject o = load(c);
            JSONObject t = new JSONObject();
            t.put("id", "t" + System.currentTimeMillis());
            t.put("t", name);
            t.put("cr", today());
            if (rem != null && !rem.isEmpty()) t.put("rem", rem);
            if (days != null) t.put("days", days);
            o.getJSONArray("tasks").put(t);
            save(c, o);
        } catch (Exception ignored) {
        }
    }

    static void updateTask(Context c, String id, String name, String rem, JSONArray days) {
        try {
            JSONObject o = load(c);
            JSONObject t = find(o, id);
            if (t == null) return;
            t.put("t", name);
            if (rem == null || rem.isEmpty()) t.remove("rem");
            else t.put("rem", rem);
            if (days == null) t.remove("days");
            else t.put("days", days);
            save(c, o);
        } catch (Exception ignored) {
        }
    }

    static void archive(Context c, String id) {
        try {
            JSONObject o = load(c);
            JSONObject t = find(o, id);
            if (t == null) return;
            t.put("arch", today());
            save(c, o);
        } catch (Exception ignored) {
        }
    }

    static void restore(Context c, String id) {
        try {
            JSONObject o = load(c);
            JSONObject t = find(o, id);
            if (t == null) return;
            t.remove("arch");
            t.put("cr", today());
            save(c, o);
        } catch (Exception ignored) {
        }
    }

    static String note(JSONObject o, String k) {
        return o.optJSONObject("notes").optString(k, "");
    }

    static void setNote(Context c, String k, String text) {
        try {
            JSONObject o = load(c);
            if (text.trim().isEmpty()) o.getJSONObject("notes").remove(k);
            else o.getJSONObject("notes").put(k, text);
            save(c, o);
        } catch (Exception ignored) {
        }
    }

    static boolean importJson(Context c, String s) {
        try {
            JSONObject o = new JSONObject(s.trim());
            if (o.optJSONArray("tasks") == null) return false;
            if (o.optJSONObject("done") == null) o.put("done", new JSONObject());
            if (o.optJSONObject("notes") == null) o.put("notes", new JSONObject());
            save(c, o);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
