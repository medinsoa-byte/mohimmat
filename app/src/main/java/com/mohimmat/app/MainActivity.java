package com.mohimmat.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    static final int BG = Color.parseColor("#EAF1EE");
    static final int INK = Color.parseColor("#10302A");
    static final int MUTE = Color.parseColor("#5E7A73");
    static final int ACC = Color.parseColor("#1D6B58");
    static final int LINE = Color.parseColor("#CFDCD7");

    Calendar vm;
    EditText input;
    String draft = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        vm = Calendar.getInstance();
        vm.set(Calendar.DAY_OF_MONTH, 1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Notifier.update(this);
        render();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        Notifier.update(this);
    }

    int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) g.setStroke(dp(2), stroke);
        return g;
    }

    TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    Button button(String s, int fill, int fg) {
        Button x = new Button(this);
        x.setText(s);
        x.setAllCaps(false);
        x.setTextColor(fg);
        x.setTextSize(16);
        x.setBackground(shape(fill, fill == Color.WHITE ? LINE : 0, 14));
        return x;
    }

    void render() {
        JSONObject data = Store.load(this);
        JSONArray tasks = data.optJSONArray("tasks");
        String today = Store.today();

        if (input != null) draft = input.getText().toString();

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(40), dp(16), dp(40));
        sv.addView(l);

        l.addView(text(getString(R.string.title), 28, INK, true));
        TextView date = text(new SimpleDateFormat("EEEE d MMMM", new Locale("ar")).format(new Date()), 16, MUTE, false);
        l.addView(date);
        int done = Store.countDone(data, today);
        TextView prog = text(tasks.length() > 0 ? getString(R.string.progress, done, tasks.length()) : "", 16, INK, true);
        prog.setPadding(0, dp(12), 0, dp(8));
        l.addView(prog);

        if (tasks.length() == 0) {
            l.addView(text(getString(R.string.empty), 16, MUTE, false));
        }

        for (int i = 0; i < tasks.length(); i++) {
            final String id = tasks.optJSONObject(i).optString("id");
            String name = tasks.optJSONObject(i).optString("t");
            boolean on = Store.isDone(data, today, id);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.setMargins(0, dp(6), 0, dp(6));
            row.setLayoutParams(rp);

            Button t = button((on ? "✓  " : "○  ") + name, on ? ACC : Color.WHITE, on ? Color.WHITE : INK);
            t.setTextSize(20);
            t.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            t.setPadding(dp(18), dp(16), dp(18), dp(16));
            t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            t.setOnClickListener(v -> {
                Store.toggle(this, id);
                Notifier.update(this);
                render();
            });
            row.addView(t);

            TextView del = text(getString(R.string.delete), 14, MUTE, false);
            del.setPadding(dp(12), dp(12), dp(12), dp(12));
            del.setOnClickListener(v -> {
                Store.deleteTask(this, id);
                Notifier.update(this);
                render();
            });
            row.addView(del);
            l.addView(row);
        }

        LinearLayout add = new LinearLayout(this);
        add.setOrientation(LinearLayout.HORIZONTAL);
        add.setPadding(0, dp(16), 0, dp(24));
        input = new EditText(this);
        input.setHint(R.string.hint);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(draft);
        input.setTextColor(INK);
        input.setBackground(shape(Color.WHITE, LINE, 14));
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        Button addBtn = button(getString(R.string.add), ACC, Color.WHITE);
        addBtn.setOnClickListener(v -> {
            String s = input.getText().toString().trim();
            if (s.isEmpty()) return;
            draft = "";
            Store.addTask(this, s);
            Notifier.update(this);
            render();
        });
        add.addView(input);
        add.addView(addBtn);
        l.addView(add);

        // month navigation
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        Button prev = button(getString(R.string.prev), Color.WHITE, INK);
        prev.setTextSize(13);
        prev.setOnClickListener(v -> {
            vm.add(Calendar.MONTH, -1);
            render();
        });
        Button next = button(getString(R.string.next), Color.WHITE, INK);
        next.setTextSize(13);
        Calendar now = Calendar.getInstance();
        boolean isCur = vm.get(Calendar.YEAR) == now.get(Calendar.YEAR) && vm.get(Calendar.MONTH) == now.get(Calendar.MONTH);
        next.setEnabled(!isCur);
        next.setAlpha(isCur ? 0.35f : 1f);
        next.setOnClickListener(v -> {
            vm.add(Calendar.MONTH, 1);
            render();
        });
        TextView mt = text(new SimpleDateFormat("MMMM yyyy", new Locale("ar")).format(vm.getTime()), 17, INK, true);
        mt.setGravity(Gravity.CENTER);
        mt.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        nav.addView(prev);
        nav.addView(mt);
        nav.addView(next);
        l.addView(nav);

        // month grid
        String[] names = {"أحد", "إثن", "ثلا", "أرب", "خمي", "جمع", "سبت"};
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setPadding(0, dp(10), 0, dp(4));
        for (String n : names) {
            TextView h = text(n, 12, MUTE, false);
            h.setGravity(Gravity.CENTER);
            h.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            head.addView(h);
        }
        l.addView(head);

        int offset = vm.get(Calendar.DAY_OF_WEEK) - 1;
        int last = vm.getActualMaximum(Calendar.DAY_OF_MONTH);
        int cells = ((offset + last + 6) / 7) * 7;
        int fullDays = 0;
        LinearLayout week = null;
        for (int c = 0; c < cells; c++) {
            if (c % 7 == 0) {
                week = new LinearLayout(this);
                week.setOrientation(LinearLayout.HORIZONTAL);
                l.addView(week);
            }
            int day = c - offset + 1;
            TextView cell = text("", 15, MUTE, true);
            cell.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(44), 1f);
            cp.setMargins(dp(3), dp(3), dp(3), dp(3));
            cell.setLayoutParams(cp);
            if (day >= 1 && day <= last) {
                Calendar d = (Calendar) vm.clone();
                d.set(Calendar.DAY_OF_MONTH, day);
                String k = Store.key(d);
                int n = Store.countDone(data, k);
                boolean full = tasks.length() > 0 && n == tasks.length();
                if (full) fullDays++;
                cell.setText(full ? "✓" : String.valueOf(day));
                if (full) {
                    cell.setBackground(shape(ACC, 0, 10));
                    cell.setTextColor(Color.WHITE);
                } else if (n > 0) {
                    cell.setBackground(shape(Color.TRANSPARENT, ACC, 10));
                    cell.setTextColor(ACC);
                } else {
                    cell.setBackground(shape(Color.TRANSPARENT, LINE, 10));
                }
                if (k.equals(today)) cell.setTextColor(full ? Color.WHITE : INK);
                if (k.compareTo(today) > 0) cell.setAlpha(0.4f);
            }
            week.addView(cell);
        }

        TextView sum = text(getString(R.string.full_days, fullDays), 15, MUTE, false);
        sum.setGravity(Gravity.CENTER);
        sum.setPadding(0, dp(14), 0, 0);
        l.addView(sum);

        setContentView(sv);
    }
}
