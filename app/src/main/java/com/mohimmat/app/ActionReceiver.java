package com.mohimmat.app;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

public class ActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        String id = i.getStringExtra("id");
        if ("com.mohimmat.app.DONE".equals(a) && id != null) {
            Store.setDone(c, id, true);
            c.getSystemService(NotificationManager.class).cancel(Notifier.remindId(id));
        } else if ("com.mohimmat.app.TOGGLE".equals(a) && id != null) {
            Store.toggle(c, id);
        } else if ("com.mohimmat.app.REMIND".equals(a) && id != null) {
            JSONObject o = Store.load(c);
            JSONObject t = Store.find(o, id);
            String k = Store.today();
            if (t != null && Store.due(t, k) && !Store.isDone(o, k, id)) Notifier.remind(c, t);
        } else if ("com.mohimmat.app.WEEKLY".equals(a)) {
            Notifier.weekly(c);
        }
        Notifier.update(c);
    }
}
