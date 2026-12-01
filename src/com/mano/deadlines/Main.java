package com.mano.deadlines;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.util.*;

public class Main extends Activity {
    static final int BG = Color.parseColor("#06130F"), CARD = Color.parseColor("#0F2620"), ACC = Color.parseColor("#34D399"),
            TXT = Color.parseColor("#E8FFF6"), SUB = Color.parseColor("#86B8A5"), RED = Color.parseColor("#F87171"), YEL = Color.parseColor("#FACC15");
    SharedPreferences sp; LinearLayout body; JSONArray arr = new JSONArray(); long picked = 0; TextView pickBtn;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(r)); return g; }
    TextView tv(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    long dayOf(long ms) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(ms); c.set(Calendar.HOUR_OF_DAY, 12); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }
    String dstr(long ms) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(ms); return c.get(Calendar.DAY_OF_MONTH) + "/" + (c.get(Calendar.MONTH) + 1) + "/" + c.get(Calendar.YEAR); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); sp = getSharedPreferences("d", 0);
        try { arr = new JSONArray(sp.getString("c", "[]")); } catch (Exception e) { arr = new JSONArray(); }
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG); sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(40), dp(16), dp(40)); sv.addView(c);
        c.addView(tv("📝 مواعيد التسليم", 28, ACC, true));
        c.addView(tv("الواجبات والمشاريع مرتبة بالأقرب موعداً", 14, SUB, false));
        TextView add = tv("＋ مهمة جديدة", 16, Color.BLACK, true); add.setGravity(Gravity.CENTER); add.setPadding(dp(14), dp(14), dp(14), dp(14)); add.setBackground(bg(ACC, 16)); add.setOnClickListener(v -> edit()); c.addView(add, lp(14));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); c.addView(body, lp(6));
        setContentView(sv); render();
    }

    void save() { sp.edit().putString("c", arr.toString()).apply(); render(); }

    void render() {
        body.removeAllViews();
        if (arr.length() == 0) { body.addView(tv("اكتب الواجب أو المشروع واختار آخر موعد. هيترتبوا تلقائي وهتشوف الأيام المتبقية.", 14, SUB, false), lp(10)); return; }
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o != null) l.add(o); }
        Collections.sort(l, (x, y) -> { int dx = x.optBoolean("x") ? 1 : 0, dy = y.optBoolean("x") ? 1 : 0; if (dx != dy) return dx - dy; return Long.compare(x.optLong("d"), y.optLong("d")); });
        long today = dayOf(System.currentTimeMillis());
        for (final JSONObject o : l) {
            boolean done = o.optBoolean("x");
            long days = Math.round((o.optLong("d") - today) / 86400000.0);
            String st; int col;
            if (done) { st = "تم التسليم ✅"; col = SUB; }
            else if (days < 0) { st = "متأخر " + (-days) + " يوم ⛔"; col = RED; }
            else if (days == 0) { st = "النهاردة! ⚠️"; col = RED; }
            else if (days == 1) { st = "بكرة"; col = YEL; }
            else { st = "باقي " + days + " يوم"; col = days <= 3 ? YEL : ACC; }
            LinearLayout c = new LinearLayout(this); c.setGravity(Gravity.CENTER_VERTICAL); c.setPadding(dp(14), dp(12), dp(14), dp(12)); c.setBackground(bg(CARD, 14));
            CheckBox cb = new CheckBox(this); cb.setChecked(done); cb.setOnClickListener(v -> { try { o.put("x", !o.optBoolean("x")); } catch (Exception e) {} save(); }); c.addView(cb);
            LinearLayout m = new LinearLayout(this); m.setOrientation(LinearLayout.VERTICAL); m.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            TextView t = tv(o.optString("n"), 16, done ? SUB : TXT, true); if (done) t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG); m.addView(t);
            String sub = dstr(o.optLong("d")) + (o.optString("s").isEmpty() ? "" : " • " + o.optString("s")); m.addView(tv(sub, 12, SUB, false));
            m.addView(tv(st, 14, col, true)); c.addView(m);
            TextView del = tv("🗑", 18, RED, false); del.setPadding(dp(8), dp(8), dp(8), dp(8));
            del.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("حذف المهمة؟").setPositiveButton("حذف", (x, y) -> { for (int i = 0; i < arr.length(); i++) if (arr.optJSONObject(i) == o) { arr.remove(i); break; } save(); }).setNegativeButton("إلغاء", null).show());
            c.addView(del); body.addView(c, lp(8));
        }
    }

    void edit() {
        picked = 0;
        LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20), dp(10), dp(20), 0); f.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        final EditText n = new EditText(this); n.setHint("المهمة (مثلاً: تقرير الفيزياء)"); f.addView(n);
        final EditText s = new EditText(this); s.setHint("المادة (اختياري)"); f.addView(s);
        pickBtn = tv("📅 اختر آخر موعد", 15, Color.BLACK, true); pickBtn.setGravity(Gravity.CENTER); pickBtn.setPadding(dp(12), dp(12), dp(12), dp(12)); pickBtn.setBackground(bg(ACC, 12));
        pickBtn.setOnClickListener(v -> { Calendar c = Calendar.getInstance(); new DatePickerDialog(this, (dp0, y, mo, d) -> { Calendar k = Calendar.getInstance(); k.set(y, mo, d); picked = dayOf(k.getTimeInMillis()); pickBtn.setText("📅 " + dstr(picked)); }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show(); });
        f.addView(pickBtn, lp(12));
        new AlertDialog.Builder(this).setTitle("مهمة جديدة").setView(f).setPositiveButton("حفظ", (x, y) -> {
            String nm = n.getText().toString().trim();
            if (nm.isEmpty() || picked == 0) { Toast.makeText(this, "اكتب المهمة واختر الموعد", Toast.LENGTH_SHORT).show(); return; }
            try { JSONObject j = new JSONObject(); j.put("n", nm); j.put("s", s.getText().toString().trim()); j.put("d", picked); j.put("x", false); arr.put(j); save(); } catch (Exception e) {}
        }).setNegativeButton("إلغاء", null).show();
    }
}
