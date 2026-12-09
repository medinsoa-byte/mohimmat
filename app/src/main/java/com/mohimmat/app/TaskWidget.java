package com.mohimmat.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.util.List;

public class TaskWidget extends AppWidgetProvider {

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
            m.notifyAppWidgetViewDataChanged(ids, R.id.list);
        } catch (Exception ignored) {
        }
    }

    static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        JSONObject o = Store.load(c);
        String k = Store.today();
        List<JSONObject> due = Store.dueOn(o, k);
        int done = Store.countDone(o, k);

        v.setTextViewText(R.id.title, c.getString(R.string.title)
                + (due.size() > 0 ? "  (" + done + "/" + due.size() + ")" : ""));
        v.setOnClickPendingIntent(R.id.title, PendingIntent.getActivity(c, 7,
                new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        v.setRemoteAdapter(R.id.list, new Intent(c, TaskWidgetService.class));
        v.setEmptyView(R.id.list, R.id.empty);

        Intent tpl = new Intent(c, ActionReceiver.class);
        tpl.setAction("com.mohimmat.app.TOGGLE");
        v.setPendingIntentTemplate(R.id.list, PendingIntent.getBroadcast(c, 300, tpl,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));
        return v;
    }
}
