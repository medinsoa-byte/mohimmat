package com.mohimmat.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if ("com.mohimmat.app.DONE".equals(i.getAction())) {
            String id = i.getStringExtra("id");
            if (id != null) Store.setDone(c, id, true);
        }
        Notifier.update(c);
    }
}
