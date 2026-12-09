package com.mohimmat.app;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class TaskWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    static class Factory implements RemoteViewsFactory {
        final Context c;
        final List<JSONObject> items = new ArrayList<>();

        Factory(Context c) {
            this.c = c;
        }

        @Override
        public void onCreate() {
        }

        @Override
        public void onDataSetChanged() {
            items.clear();
            JSONObject o = Store.load(c);
            String k = Store.today();
            for (JSONObject t : Store.dueOn(o, k)) {
                if (!Store.isDone(o, k, t.optString("id"))) items.add(t);
            }
        }

        @Override
        public void onDestroy() {
            items.clear();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public RemoteViews getViewAt(int p) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_item);
            if (p < 0 || p >= items.size()) return v;
            JSONObject t = items.get(p);
            v.setTextViewText(R.id.item_text, "○  " + t.optString("t"));
            Intent fill = new Intent();
            fill.putExtra("id", t.optString("id"));
            v.setOnClickFillInIntent(R.id.item_text, fill);
            return v;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int p) {
            return p;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }
    }
}
