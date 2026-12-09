package com.mohimmat.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;
import org.json.JSONObject;

public class TaskWidget extends AppWidgetProvider {

    static final int[] ROWS = {R.id.t0, R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5};

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        refresh(c);
    }

    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, TaskWidget.class));
            if (ids == null || ids.length == 0) return;
            m.updateAppWidget(ids, build(c));
        } catch (Exception ignored) {
        }
    }

    static RemoteViews build(Context c) throws Exception {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        JSONObject o = Store.load(c);
        String k = Store.today();
        List<JSONObject> tasks = Store.dueOn(o, k);
        int done = Store.countDone(o, k);

        v.setTextViewText(R.id.title, c.getString(R.string.title) + (tasks.size() > 0 ? "  (" + done + "/" + tasks.size() + ")" : ""));
        Intent open = new Intent(c, MainActivity.class);
        v.setOnClickPendingIntent(R.id.title, PendingIntent.getActivity(c, 7, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        for (int i = 0; i < ROWS.length; i++) {
            if (i < tasks.size()) {
                JSONObject t = tasks.get(i);
                String id = t.getString("id");
                boolean d = Store.isDone(o, k, id);
                v.setViewVisibility(ROWS[i], View.VISIBLE);
                v.setTextViewText(ROWS[i], (d ? "✓  " : "○  ") + t.getString("t"));
                v.setTextColor(ROWS[i], Color.parseColor(d ? "#5E7A73" : "#10302A"));
                Intent in = new Intent(c, ActionReceiver.class);
                in.setAction("com.mohimmat.app.TOGGLE");
                in.putExtra("id", id);
                v.setOnClickPendingIntent(ROWS[i], PendingIntent.getBroadcast(c, 100 + id.hashCode(), in,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            } else {
                v.setViewVisibility(ROWS[i], View.GONE);
            }
        }
        return v;
    }
}
