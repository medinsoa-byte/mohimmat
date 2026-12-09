package com.mohimmat.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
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
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    static final int BG = Color.parseColor("#EAF1EE");
    static final int INK = Color.parseColor("#10302A");
    static final int MUTE = Color.parseColor("#5E7A73");
    static final int ACC = Color.parseColor("#1D6B58");
    static final int LINE = Color.parseColor("#CFDCD7");

    static final String[] DAYS = {"الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};

    Calendar vm;
    EditText noteInput;
    boolean showDone = false;
    int tab = 0;
    int scrollY = 0;
    ScrollView sv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        vm = Store.todayCal();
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

    // ---------- helpers ----------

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

    LinearLayout.LayoutParams margins(int w, int h, int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(0, dp(top), 0, dp(bottom));
        return p;
    }

    void changed() {
        Notifier.update(this);
        render();
    }

    String remLabel(String rem) {
        return rem.isEmpty() ? "التذكير: بدون" : "التذكير: " + rem;
    }

    String daysLabel(boolean[] sel) {
        int n = 0;
        for (boolean s : sel) if (s) n++;
        if (n == 0 || n == 7) return "الأيام: كل يوم";
        StringBuilder sb = new StringBuilder("الأيام: ");
        boolean first = true;
        for (int i = 0; i < 7; i++) {
            if (sel[i]) {
                if (!first) sb.append("، ");
                sb.append(DAYS[i]);
                first = false;
            }
        }
        return sb.toString();
    }

    // ---------- dialogs ----------

    void showTaskDialog(final JSONObject task) {
        final boolean edit = task != null;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), 0);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        final EditText name = new EditText(this);
        name.setHint("اسم المهمة");
        name.setSingleLine(true);
        if (edit) name.setText(task.optString("t"));
        box.addView(name);

        final String[] rem = {edit ? task.optString("rem", "") : ""};
        final boolean[] sel = new boolean[7];
        JSONArray dd = edit ? task.optJSONArray("days") : null;
        for (int i = 0; i < 7; i++) {
            if (dd == null || dd.length() == 0) {
                sel[i] = true;
            } else {
                for (int j = 0; j < dd.length(); j++) if (dd.optInt(j) == i + 1) sel[i] = true;
            }
        }

        final Button remBtn = button(remLabel(rem[0]), Color.WHITE, INK);
        remBtn.setLayoutParams(margins(-1, -2, 12, 0));
        remBtn.setOnClickListener(v -> {
            int h = 8, m = 0;
            if (!rem[0].isEmpty()) {
                String[] p = rem[0].split(":");
                h = Integer.parseInt(p[0]);
                m = Integer.parseInt(p[1]);
            }
            new TimePickerDialog(this, (view, hh, mm) -> {
                rem[0] = String.format(Locale.US, "%02d:%02d", hh, mm);
                remBtn.setText(remLabel(rem[0]));
            }, h, m, true).show();
        });
        box.addView(remBtn);

        TextView clear = text("إزالة التذكير", 14, MUTE, false);
        clear.setPadding(dp(8), dp(8), dp(8), dp(8));
        clear.setOnClickListener(v -> {
            rem[0] = "";
            remBtn.setText(remLabel(rem[0]));
        });
        box.addView(clear);

        final Button daysBtn = button(daysLabel(sel), Color.WHITE, INK);
        daysBtn.setLayoutParams(margins(-1, -2, 4, 8));
        daysBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("أيام المهمة")
                .setMultiChoiceItems(DAYS, sel, (d, i, chk) -> sel[i] = chk)
                .setPositiveButton("تم", (d, w) -> daysBtn.setText(daysLabel(sel)))
                .show());
        box.addView(daysBtn);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(edit ? "تعديل المهمة" : "مهمة جديدة")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) return;
                    int cnt = 0;
                    for (boolean s : sel) if (s) cnt++;
                    JSONArray days = null;
                    if (cnt > 0 && cnt < 7) {
                        days = new JSONArray();
                        for (int i = 0; i < 7; i++) if (sel[i]) days.put(i + 1);
                    }
                    if (edit) Store.updateTask(this, task.optString("id"), n, rem[0], days);
                    else Store.addTask(this, n, rem[0], days);
                    changed();
                })
                .setNegativeButton("إلغاء", null);
        if (edit) {
            b.setNeutralButton("أرشفة", (d, w) -> {
                Store.archive(this, task.optString("id"));
                changed();
            });
        }
        b.show();
    }

    void showDayDialog(String k) {
        JSONObject data = Store.load(this);
        StringBuilder sb = new StringBuilder();
        List<JSONObject> due = Store.dueOn(data, k);
        if (due.isEmpty()) sb.append("ما كان في مهام هاليوم.");
        for (JSONObject t : due) {
            boolean d = Store.isDone(data, k, t.optString("id"));
            sb.append(d ? "✓ " : "○ ").append(t.optString("t")).append("\n");
        }
        String note = Store.note(data, k);
        if (!note.isEmpty()) sb.append("\nملاحظة:\n").append(note);
        String title = new SimpleDateFormat("EEEE d MMMM", new Locale("ar")).format(Store.parse(k).getTime());
        new AlertDialog.Builder(this).setTitle(title).setMessage(sb.toString().trim())
                .setPositiveButton("تمام", null).show();
    }

    void backup(JSONObject data) {
        Intent s = new Intent(Intent.ACTION_SEND);
        s.setType("text/plain");
        s.putExtra(Intent.EXTRA_TEXT, data.toString());
        startActivity(Intent.createChooser(s, "نسخ احتياطي"));
    }

    void restoreDialog() {
        final EditText in = new EditText(this);
        in.setHint("الصق النسخة الاحتياطية هنا");
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        in.setMinLines(4);
        in.setGravity(Gravity.TOP);
        new AlertDialog.Builder(this)
                .setTitle("استرجاع")
                .setMessage("رح تنستبدل بياناتك الحالية بالنسخة اللي بتلصقها.")
                .setView(in)
                .setPositiveButton("استرجع", (d, w) -> {
                    boolean ok = Store.importJson(this, in.getText().toString());
                    Toast.makeText(this, ok ? "تم الاسترجاع" : "النسخة مش صحيحة", Toast.LENGTH_LONG).show();
                    if (ok) changed();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ---------- screen ----------

    void render() {
        if (sv != null) scrollY = sv.getScrollY();
        final JSONObject data = Store.load(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(40), dp(16), dp(24));
        sv.addView(l);

        if (tab == 0) {
            todayTab(l, data);
        } else {
            noteInput = null;
            if (tab == 1) historyTab(l, data);
            else moreTab(l, data);
        }

        root.addView(sv);
        root.addView(bottomBar());
        setContentView(root);
        final int y = scrollY;
        sv.post(() -> sv.scrollTo(0, y));
    }

    View bottomBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Color.WHITE);
        bar.setPadding(0, dp(6), 0, dp(10));
        String[] labels = {"📋 اليوم", "📅 السجل", "⚙ المزيد"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = text(labels[i], 15, i == tab ? ACC : MUTE, i == tab);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(12), 0, dp(12));
            t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            t.setOnClickListener(v -> {
                if (tab == 0 && noteInput != null) {
                    Store.setNote(this, Store.today(), noteInput.getText().toString());
                }
                noteInput = null;
                if (tab != idx) scrollY = 0;
                tab = idx;
                render();
            });
            bar.addView(t);
        }
        return bar;
    }

    void todayTab(LinearLayout l, JSONObject data) {
        final String today = Store.today();
        JSONArray all = data.optJSONArray("tasks");
        List<JSONObject> due = Store.dueOn(data, today);
        List<JSONObject> left = new ArrayList<>();
        List<JSONObject> finished = new ArrayList<>();
        for (JSONObject t : due) {
            if (Store.isDone(data, today, t.optString("id"))) finished.add(t);
            else left.add(t);
        }
        String draft = noteInput != null ? noteInput.getText().toString() : Store.note(data, today);

        l.addView(text(getString(R.string.title), 28, INK, true));
        l.addView(text(new SimpleDateFormat("EEEE d MMMM", new Locale("ar")).format(Store.todayCal().getTime()), 16, MUTE, false));

        TextView prog = text(due.size() > 0 ? getString(R.string.progress, finished.size(), due.size()) : "", 16, INK, true);
        prog.setPadding(0, dp(12), 0, 0);
        l.addView(prog);
        TextView streak = text("🔥 سلسلة الأيام: " + Store.streak(data), 16, ACC, true);
        streak.setPadding(0, dp(2), 0, dp(8));
        l.addView(streak);

        if (due.isEmpty()) {
            l.addView(text("ما في مهام لليوم.", 16, MUTE, false));
        } else if (left.isEmpty()) {
            TextView ok = text("✓ خلّصت كل مهام اليوم!\nبترجع كلها الساعة 6 الصبح.", 18, ACC, true);
            ok.setPadding(0, dp(8), 0, dp(8));
            l.addView(ok);
        }

        for (final JSONObject t : left) {
            final String id = t.optString("id");
            String rem = t.optString("rem", "");

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutParams(margins(-1, -2, 6, 6));

            Button b = button("○  " + t.optString("t") + (rem.isEmpty() ? "" : "   ⏰ " + rem), Color.WHITE, INK);
            b.setTextSize(20);
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            b.setPadding(dp(18), dp(16), dp(18), dp(16));
            b.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            b.setOnClickListener(v -> {
                Store.toggle(this, id);
                changed();
            });
            row.addView(b);

            TextView edit = text("تعديل", 14, MUTE, false);
            edit.setPadding(dp(12), dp(12), dp(12), dp(12));
            edit.setOnClickListener(v -> showTaskDialog(t));
            row.addView(edit);
            l.addView(row);
        }

        StringBuilder notToday = new StringBuilder();
        for (int i = 0; i < all.length(); i++) {
            JSONObject t = all.optJSONObject(i);
            if (t != null && t.optString("arch", "").isEmpty() && !Store.due(t, today)) {
                if (notToday.length() > 0) notToday.append("، ");
                notToday.append(t.optString("t"));
            }
        }
        if (notToday.length() > 0) {
            TextView nt = text("مهام مش لليوم: " + notToday, 14, MUTE, false);
            nt.setPadding(0, dp(8), 0, 0);
            l.addView(nt);
        }

        Button addTask = button("+ مهمة جديدة", ACC, Color.WHITE);
        addTask.setLayoutParams(margins(-1, -2, 16, 8));
        addTask.setOnClickListener(v -> showTaskDialog(null));
        l.addView(addTask);

        if (!finished.isEmpty()) {
            TextView dt = text("المنجزة اليوم (" + finished.size() + ") " + (showDone ? "▴" : "▾"), 16, INK, true);
            dt.setPadding(0, dp(16), 0, dp(6));
            dt.setOnClickListener(v -> {
                showDone = !showDone;
                render();
            });
            l.addView(dt);
            if (showDone) {
                for (final JSONObject t : finished) {
                    final String id = t.optString("id");
                    Button b = button("✓  " + t.optString("t"), ACC, Color.WHITE);
                    b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                    b.setLayoutParams(margins(-1, -2, 4, 4));
                    b.setOnClickListener(v -> {
                        Store.toggle(this, id);
                        changed();
                    });
                    l.addView(b);
                }
            }
        }

        TextView nl = text("ملاحظة اليوم", 16, INK, true);
        nl.setPadding(0, dp(20), 0, dp(6));
        l.addView(nl);
        noteInput = new EditText(this);
        noteInput.setHint("اكتب شي قصير عن يومك");
        noteInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        noteInput.setMinLines(2);
        noteInput.setGravity(Gravity.TOP | Gravity.START);
        noteInput.setText(draft);
        noteInput.setTextColor(INK);
        noteInput.setBackground(shape(Color.WHITE, LINE, 14));
        noteInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        l.addView(noteInput);
        Button saveNote = button("حفظ الملاحظة", Color.WHITE, INK);
        saveNote.setLayoutParams(margins(-2, -2, 6, 0));
        saveNote.setOnClickListener(v -> {
            Store.setNote(this, today, noteInput.getText().toString());
            Toast.makeText(this, "انحفظت", Toast.LENGTH_SHORT).show();
        });
        l.addView(saveNote);
    }

    void historyTab(LinearLayout l, JSONObject data) {
        final String today = Store.today();
        l.addView(text("السجل", 28, INK, true));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setLayoutParams(margins(-1, -2, 12, 0));
        Button prev = button(getString(R.string.prev), Color.WHITE, INK);
        prev.setTextSize(13);
        prev.setOnClickListener(v -> {
            vm.add(Calendar.MONTH, -1);
            render();
        });
        Button next = button(getString(R.string.next), Color.WHITE, INK);
        next.setTextSize(13);
        Calendar now = Store.todayCal();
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
        int fullDays = 0, monthDue = 0, monthDone = 0;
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
                final String k = Store.key(d);
                int nd = Store.countDue(data, k);
                int n = Store.countDone(data, k);
                boolean full = nd > 0 && n == nd;
                if (full) fullDays++;
                if (k.compareTo(today) <= 0) {
                    monthDue += nd;
                    monthDone += n;
                }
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
                cell.setOnClickListener(v -> showDayDialog(k));
            }
            week.addView(cell);
        }

        String rate = monthDue > 0 ? (Math.round(100f * monthDone / monthDue) + "%") : "-";
        TextView sum = text(getString(R.string.full_days, fullDays) + "\nنسبة الإنجاز: " + rate
                + "\n🔥 سلسلة الأيام: " + Store.streak(data), 15, MUTE, false);
        sum.setGravity(Gravity.CENTER);
        sum.setPadding(0, dp(14), 0, 0);
        l.addView(sum);

        TextView hint = text("اضغط على أي يوم لتشوف تفاصيله", 13, MUTE, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, 0);
        l.addView(hint);
    }

    void moreTab(LinearLayout l, final JSONObject data) {
        l.addView(text("المزيد", 28, INK, true));

        TextView bt = text("النسخ الاحتياطي", 18, INK, true);
        bt.setPadding(0, dp(16), 0, dp(6));
        l.addView(bt);
        TextView bd = text("بتبعت بياناتك كنص (واتساب أو ملاحظات)، وبتلصقه لترجّعه.", 14, MUTE, false);
        l.addView(bd);
        LinearLayout bk = new LinearLayout(this);
        bk.setOrientation(LinearLayout.HORIZONTAL);
        bk.setLayoutParams(margins(-1, -2, 8, 0));
        Button exp = button("نسخ احتياطي", Color.WHITE, INK);
        exp.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        exp.setOnClickListener(v -> backup(data));
        Button imp = button("استرجاع", Color.WHITE, INK);
        imp.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        imp.setOnClickListener(v -> restoreDialog());
        bk.addView(exp);
        bk.addView(imp);
        l.addView(bk);

        final List<JSONObject> arch = Store.archived(data);
        TextView at = text("المهام المؤرشفة (" + arch.size() + ")", 18, INK, true);
        at.setPadding(0, dp(28), 0, dp(6));
        l.addView(at);
        if (arch.isEmpty()) {
            l.addView(text("ما في مهام مؤرشفة.", 14, MUTE, false));
        }
        for (final JSONObject t : arch) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView n = text(t.optString("t"), 16, INK, false);
            n.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            Button rs = button("استرجاع", Color.WHITE, INK);
            rs.setTextSize(13);
            rs.setOnClickListener(v -> {
                Store.restore(this, t.optString("id"));
                changed();
            });
            r.addView(n);
            r.addView(rs);
            l.addView(r);
        }

        TextView info = text("اليوم الجديد بيبدأ الساعة 6 الصبح، وقتها بترجع كل المهام.", 13, MUTE, false);
        info.setPadding(0, dp(28), 0, 0);
        l.addView(info);
    }
}
