package kw.gov.csc.diwani;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/**
 * UI-only mock of the Kuwait CSC app (kw.gov.csc.diwani) for testing the CSC-English-View
 * accessibility overlay on emulators. No network, no login, no real data. Layout and strings
 * are copied from the owner's reference screenshots (home with three sections, drawer with
 * expanding rows and chevrons, private-permission form). All Arabic strings are the exact
 * strings the overlay's dictionary knows, so the overlay translates them deterministically.
 *
 * Accessibility structure deliberately mirrors the real app: labelled containers
 * (contentDescription) carry the text for cards/rows/title bars while the visible TextViews
 * inside them are marked not-important-for-accessibility; icons are squarish text-free child
 * nodes. That is what drives the overlay's heading/card/row code paths.
 */
public class MainActivity extends Activity {
    static final int CREAM = Color.rgb(255, 253, 248);
    static final int GOLD = Color.rgb(200, 169, 106);
    static final int DARK = Color.rgb(25, 25, 25);
    static final int GREY = Color.rgb(122, 120, 114);
    static final int LINE = Color.rgb(233, 229, 221);
    static final int HEADER_GREY = Color.rgb(122, 126, 122);

    FrameLayout root;
    FrameLayout content;
    View dim;
    LinearLayout drawer;
    boolean drawerOpen = false;

    int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        w.setStatusBarColor(Color.rgb(238, 236, 230));

        root = new FrameLayout(this);
        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));

        dim = new View(this);
        dim.setBackgroundColor(Color.argb(110, 0, 0, 0));
        dim.setVisibility(View.GONE);
        dim.setOnClickListener(v -> closeDrawer());
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));

        buildDrawer();
        int dw = (int) (getResources().getDisplayMetrics().widthPixels * 0.82f);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dw, -1, Gravity.RIGHT);
        root.addView(drawer, dlp);
        drawer.setVisibility(View.GONE);

        setContentView(root);
        showHome();
    }

    // ---------- simple canvas icons (visual filler; text-free squarish nodes) ----------

    BitmapDrawable icon(String kind, int sizeDp, int color) {
        int s = dp(sizeDp);
        Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, s / 11f));
        p.setStrokeCap(Paint.Cap.ROUND);
        float m = s * 0.18f;
        switch (kind) {
            case "menu":
                for (int i = 0; i < 3; i++) { float y = m + i * (s - 2 * m) / 2f; c.drawLine(m, y, s - m, y, p); }
                break;
            case "back": { // > shape (RTL back)
                Path pt = new Path(); pt.moveTo(m, m); pt.lineTo(s - m, s / 2f); pt.lineTo(m, s - m); c.drawPath(pt, p); break; }
            case "chev": { // v shape
                Path pt = new Path(); pt.moveTo(m, s * 0.36f); pt.lineTo(s / 2f, s * 0.64f); pt.lineTo(s - m, s * 0.36f); c.drawPath(pt, p); break; }
            case "bell":
                c.drawArc(new RectF(m, m, s - m, s * 0.72f), 180, 180, false, p);
                c.drawLine(m, s * 0.44f, m, s * 0.72f, p);
                c.drawLine(s - m, s * 0.44f, s - m, s * 0.72f, p);
                c.drawLine(m * 0.7f, s * 0.72f, s - m * 0.7f, s * 0.72f, p);
                p.setStyle(Paint.Style.FILL); c.drawCircle(s / 2f, s * 0.82f, s * 0.07f, p);
                break;
            case "clock":
                c.drawCircle(s / 2f, s / 2f, s / 2f - m * 0.7f, p);
                c.drawLine(s / 2f, s / 2f, s / 2f, s * 0.28f, p);
                c.drawLine(s / 2f, s / 2f, s * 0.68f, s * 0.6f, p);
                break;
            case "cal":
                c.drawRoundRect(new RectF(m, m * 1.3f, s - m, s - m), s * 0.08f, s * 0.08f, p);
                c.drawLine(m, s * 0.4f, s - m, s * 0.4f, p);
                c.drawLine(s * 0.35f, m * 0.8f, s * 0.35f, m * 1.8f, p);
                c.drawLine(s * 0.65f, m * 0.8f, s * 0.65f, m * 1.8f, p);
                break;
            case "doc":
                c.drawRoundRect(new RectF(m * 1.2f, m * 0.8f, s - m * 1.2f, s - m * 0.8f), s * 0.06f, s * 0.06f, p);
                for (int i = 0; i < 3; i++) { float y = s * (0.32f + i * 0.16f); c.drawLine(s * 0.32f, y, s * 0.68f, y, p); }
                break;
            case "med":
                c.drawCircle(s / 2f, s / 2f, s / 2f - m * 0.6f, p);
                c.drawLine(s / 2f, s * 0.3f, s / 2f, s * 0.7f, p);
                c.drawLine(s * 0.3f, s / 2f, s * 0.7f, s / 2f, p);
                break;
            case "bag":
                c.drawRoundRect(new RectF(m, s * 0.34f, s - m, s - m), s * 0.08f, s * 0.08f, p);
                c.drawArc(new RectF(s * 0.34f, m * 0.7f, s * 0.66f, s * 0.5f), 180, 180, false, p);
                break;
            case "bed":
                c.drawLine(m, s - m, m, s * 0.35f, p);
                c.drawLine(m, s * 0.6f, s - m, s * 0.6f, p);
                c.drawLine(m, s - m, s - m, s - m, p);
                c.drawLine(s - m, s - m, s - m, s * 0.45f, p);
                break;
            case "search":
                c.drawCircle(s * 0.44f, s * 0.44f, s * 0.24f, p);
                c.drawLine(s * 0.62f, s * 0.62f, s - m, s - m, p);
                break;
            case "user":
                c.drawCircle(s / 2f, s * 0.34f, s * 0.16f, p);
                c.drawArc(new RectF(m, s * 0.52f, s - m, s * 1.15f), 180, 180, false, p);
                break;
            case "star": {
                Path pt = new Path();
                pt.moveTo(s / 2f, m); pt.lineTo(s * 0.63f, s * 0.4f); pt.lineTo(s - m, s * 0.42f);
                pt.lineTo(s * 0.7f, s * 0.62f); pt.lineTo(s * 0.78f, s - m); pt.lineTo(s / 2f, s * 0.76f);
                pt.lineTo(s * 0.22f, s - m); pt.lineTo(s * 0.3f, s * 0.62f); pt.lineTo(m, s * 0.42f);
                pt.lineTo(s * 0.37f, s * 0.4f); pt.close(); c.drawPath(pt, p); break; }
            default:
                c.drawCircle(s / 2f, s / 2f, s / 2f - m, p);
        }
        return new BitmapDrawable(getResources(), bmp);
    }

    ImageView iconView(String kind, int sizeDp, int color, View.OnClickListener onClick) {
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(icon(kind, sizeDp, color));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        iv.setLayoutParams(lp);
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES); // squarish text-free node
        if (onClick != null) iv.setOnClickListener(onClick);
        return iv;
    }

    TextView vis(String t, float sp, int color, int style, int gravity) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(null, style);
        tv.setGravity(gravity);
        tv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); // container carries the text
        return tv;
    }

    TextView label(String t, float sp, int color, int style) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(null, style);
        tv.setGravity(Gravity.RIGHT);
        return tv; // real a11y node (like the form labels in the real app)
    }

    View hspace(int w, float weight) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(w == 0 ? 0 : dp(w), 1, weight));
        return v;
    }

    GradientDrawable rounded(int color, float rDp, boolean stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(rDp));
        if (stroke) g.setStroke(dp(0.8f), LINE);
        return g;
    }

    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }

    // ---------- top bar (reproduces the Home title case: labelled container + icon children) ----------

    LinearLayout topBar(String title, boolean withBack) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(CREAM);
        bar.setContentDescription(title);
        bar.setPadding(dp(14), 0, dp(14), 0);
        bar.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(56)));
        if (withBack) {
            ImageView b = iconView("back", 20, DARK, v -> onBackPressed());
            bar.addView(b);
            bar.addView(hspace(10, 0));
        }
        bar.addView(iconView("menu", 21, DARK, v -> toggleDrawer()));
        bar.addView(hspace(10, 0));
        bar.addView(vis(title, 16, DARK, android.graphics.Typeface.BOLD, Gravity.RIGHT));
        bar.addView(hspace(0, 1f));
        bar.addView(iconView("bell", 22, GREY, v -> toast("تنبيهات")));
        return bar;
    }

    // ---------- home ----------

    void showHome() {
        content.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(CREAM);
        col.addView(topBar("الرئيسية", false));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(4), dp(12), dp(12));

        body.addView(section("الاستئذانات", new String[][]{
            {"إذن مراجعة طبية", "med"}, {"اذن رسمي", "bag"}, {"اذن خاص", "clock"}}));
        body.addView(section("الإجازات", new String[][]{
            {"اجازة دورية", "bag"}, {"اجازة طارئة", "bed"}}));
        body.addView(section("الشهادات", new String[][]{
            {"شهادة استمرارية تحويل الراتب", "doc"}, {"شهادة تفصيل الراتب", "doc"}, {"شهادة التدرج الوظيفى", "doc"}}));

        View pad = new View(this);
        pad.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(420))); // force scrollability
        body.addView(pad);

        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        content.addView(col);
    }

    LinearLayout section(String name, String[][] cards) {
        LinearLayout sec = new LinearLayout(this);
        sec.setOrientation(LinearLayout.VERTICAL);
        sec.setContentDescription(name); // Fix-1-style heading node: big container, own text, children
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        sec.setLayoutParams(lp);

        TextView h = vis(name, 17, DARK, android.graphics.Typeface.BOLD, Gravity.RIGHT);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.setMargins(dp(4), dp(8), dp(4), dp(10));
        h.setLayoutParams(hlp);
        sec.addView(h);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] cd : cards) {
            row.addView(card(cd[0], cd[1]));
        }
        sec.addView(row);
        return sec;
    }

    LinearLayout card(String labelText, String iconKind) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setContentDescription(labelText);
        c.setBackground(rounded(Color.WHITE, 14, true));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(112), 1f);
        lp.setMargins(dp(5), 0, dp(5), 0);
        c.setLayoutParams(lp);
        c.setOnClickListener(v -> {
            if (labelText.equals("اذن خاص")) showForm(); else toast(labelText);
        });
        c.addView(iconView(iconKind, 44, GOLD, null));
        TextView t = vis(labelText, 12, DARK, android.graphics.Typeface.NORMAL, Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(8);
        t.setLayoutParams(tlp);
        c.addView(t);
        return c;
    }

    // ---------- drawer ----------

    void buildDrawer() {
        drawer = new LinearLayout(this);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackgroundColor(Color.WHITE);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER);
        head.setBackgroundColor(HEADER_GREY);
        head.setPadding(dp(12), dp(14), dp(12), dp(14));
        TextView nm = label("مستخدم تجريبي", 15, Color.WHITE, android.graphics.Typeface.BOLD);
        nm.setGravity(Gravity.CENTER);
        head.addView(nm);
        TextView org = label("الهيئة العامة لشؤون ذوي الإعاقة", 11, DARK, android.graphics.Typeface.NORMAL);
        org.setGravity(Gravity.CENTER);
        org.setBackground(rounded(Color.WHITE, 4, false));
        org.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-2, -2);
        olp.setMargins(0, dp(6), 0, dp(6));
        org.setLayoutParams(olp);
        head.addView(org);
        TextView sub = label("موظف تجريبي - بيانات وهمية للاختبار", 10, Color.rgb(235, 233, 228), android.graphics.Typeface.NORMAL);
        sub.setGravity(Gravity.CENTER);
        head.addView(sub);
        drawer.addView(head);

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        addRow(rows, "الرئيسية", "menu", null, this::showHome);
        addRow(rows, "بحث", "search", null, () -> toast("بحث"));
        addRow(rows, "بياناتي", "user", null, () -> toast("بياناتي"));
        addRow(rows, "استئذاناتي", "clock", new String[]{"الاستئذانات المعتمدة", "الاستئذانات تحت الدراسة", "الاستئذانات المرفوضة"}, null);
        addRow(rows, "مهمة رسمية", "bag", new String[]{"طلب مهمة رسمية"}, null);
        addRow(rows, "إجازاتي", "doc", new String[]{"الإجازات  المعتمدة", "الإجازات تحت الدراسة", "الإجازات المرفوضة"}, null);
        addRow(rows, "استبدال الاجازات", "doc", new String[]{"طلبات الاجازات"}, null);
        addRow(rows, "النماذج الإلكترونية", "doc", new String[]{"طلبات الشهادات"}, null);
        addRow(rows, "الشهادات", "doc", null, () -> toast("الشهادات"));
        addRow(rows, "الاقتراحات و الاستفسارات", "star", null, () -> toast("الاقتراحات"));
        addRow(rows, "الحضور والانصراف", "cal", null, () -> toast("الحضور"));

        ScrollView sv = new ScrollView(this);
        sv.addView(rows);
        drawer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    }

    void addRow(LinearLayout parent, String labelText, String iconKind, String[] children, Runnable nav) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setContentDescription(labelText); // Fix-2/3 row: label + squarish text-free children
        r.setPadding(dp(16), 0, dp(16), 0);
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(52)));
        r.setBackgroundColor(Color.WHITE);

        TextView t = vis(labelText, 14, DARK, android.graphics.Typeface.BOLD, Gravity.RIGHT);
        LinearLayout sub = new LinearLayout(this);
        sub.setOrientation(LinearLayout.VERTICAL);
        sub.setVisibility(View.GONE);
        sub.setPadding(dp(28), 0, 0, 0);
        ImageView chev = children != null ? iconView("chev", 18, GREY, null) : null;

        r.addView(iconView(iconKind, 22, GREY, null));
        r.addView(hspace(12, 0));
        r.addView(t);
        r.addView(hspace(0, 1f));
        if (chev != null) r.addView(chev);

        r.setOnClickListener(v -> {
            if (children == null) { closeDrawer(); if (nav != null) nav.run(); return; }
            boolean open = sub.getVisibility() == View.VISIBLE;
            sub.setVisibility(open ? View.GONE : View.VISIBLE);
            r.setBackgroundColor(open ? Color.WHITE : GOLD); // Fix-3 expanded gold row
            t.setTextColor(open ? DARK : Color.WHITE);
            if (chev != null) chev.setRotation(open ? 0 : 180);
        });

        parent.addView(r);
        View div = new View(this);
        div.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(0.8f)));
        div.setBackgroundColor(LINE);
        parent.addView(div);
        if (children != null) {
            for (String cl : children) {
                LinearLayout sr = new LinearLayout(this);
                sr.setOrientation(LinearLayout.HORIZONTAL);
                sr.setGravity(Gravity.CENTER_VERTICAL);
                sr.setContentDescription(cl);
                sr.setPadding(dp(16), 0, dp(16), 0);
                sr.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(44)));
                sr.addView(vis(cl, 13, DARK, android.graphics.Typeface.NORMAL, Gravity.RIGHT));
                sr.setOnClickListener(v -> toast(cl));
                sub.addView(sr);
            }
            parent.addView(sub);
        }
    }

    void toggleDrawer() { if (drawerOpen) closeDrawer(); else openDrawer(); }
    void openDrawer() { drawerOpen = true; drawer.setVisibility(View.VISIBLE); dim.setVisibility(View.VISIBLE); }
    void closeDrawer() { drawerOpen = false; drawer.setVisibility(View.GONE); dim.setVisibility(View.GONE); }

    // ---------- private permission form ----------

    void showForm() {
        content.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(CREAM);
        col.addView(topBar("طلب اذن خاص", true));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(10), dp(14), dp(14));

        // summary card
        LinearLayout sum = new LinearLayout(this);
        sum.setOrientation(LinearLayout.VERTICAL);
        sum.setBackground(rounded(Color.WHITE, 14, true));
        sum.setPadding(dp(16), dp(14), dp(16), dp(14));

        LinearLayout hr = new LinearLayout(this);
        hr.setOrientation(LinearLayout.HORIZONTAL);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        hr.setContentDescription("الاستئذانات (اذن وقت قصير)");
        hr.addView(iconView("clock", 24, GOLD, null));
        hr.addView(hspace(10, 0));
        hr.addView(vis("الاستئذانات (اذن وقت قصير)", 16, DARK, android.graphics.Typeface.BOLD, Gravity.RIGHT));
        hr.addView(hspace(0, 1f));
        sum.addView(hr);
        sum.addView(vspace(12));
        sum.addView(infoRow("عدد الأذونات المتبقية:", "3"));
        sum.addView(vspace(8));
        sum.addView(infoRow("مدة الأذونات المتبقية:", "09:34"));
        body.addView(sum);
        body.addView(vspace(16));

        body.addView(label("التاريخ", 13, DARK, android.graphics.Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(fieldBox("إختر التاريخ", "cal"));
        body.addView(vspace(14));

        body.addView(label("سبب الاستئذان", 13, DARK, android.graphics.Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(fieldBox("إختر سبب الاستئذان", "chev"));
        body.addView(vspace(14));

        body.addView(label("نوع البصمة", 13, DARK, android.graphics.Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(fieldBox("اختر نوع البصمة", "chev"));
        body.addView(vspace(14));

        body.addView(label("أدخل الملاحظات", 13, DARK, android.graphics.Typeface.NORMAL));
        body.addView(vspace(6));
        EditText notes = new EditText(this);
        notes.setHint("أدخل الملاحظات");
        notes.setHintTextColor(GREY);
        notes.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        notes.setBackground(rounded(Color.WHITE, 12, true));
        notes.setMinHeight(dp(52));
        notes.setPadding(dp(14), 0, dp(14), 0);
        body.addView(notes, new LinearLayout.LayoutParams(-1, -2));
        body.addView(vspace(20));

        android.widget.Button submit = new android.widget.Button(this);
        submit.setText("تقديم الطلب");
        submit.setTextColor(Color.WHITE);
        submit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        submit.setBackground(rounded(GOLD, 24, false));
        submit.setOnClickListener(v -> toast("تم (تجريبي)"));
        body.addView(submit, new LinearLayout.LayoutParams(-1, dp(52)));

        View pad = new View(this);
        pad.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(300)));
        body.addView(pad);

        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        content.addView(col);
    }

    View vspace(int h) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h))); return v; }

    LinearLayout infoRow(String labelText, String value) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(label(labelText, 14, DARK, android.graphics.Typeface.NORMAL));
        r.addView(hspace(0, 1f));
        r.addView(label(value, 14, DARK, android.graphics.Typeface.BOLD));
        return r;
    }

    LinearLayout fieldBox(String placeholder, String iconKind) {
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.HORIZONTAL);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setContentDescription(placeholder); // row with squarish text-free icon child
        f.setBackground(rounded(Color.WHITE, 12, true));
        f.setPadding(dp(14), 0, dp(14), 0);
        f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(50)));
        f.setOnClickListener(v -> toast(placeholder));
        f.addView(vis(placeholder, 14, GREY, android.graphics.Typeface.NORMAL, Gravity.RIGHT));
        f.addView(hspace(0, 1f));
        f.addView(iconView(iconKind, 22, GREY, null));
        return f;
    }

    @Override public void onBackPressed() {
        if (drawerOpen) { closeDrawer(); return; }
        if (content.getChildCount() > 0) { showHome(); return; }
        super.onBackPressed();
    }
}
