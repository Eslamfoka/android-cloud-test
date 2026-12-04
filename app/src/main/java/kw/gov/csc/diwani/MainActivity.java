package kw.gov.csc.diwani;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * UI-only mock of the Kuwait CSC app (kw.gov.csc.diwani) for testing the CSC-English-View
 * accessibility overlay on emulators. No network, no login, no real data. Every page and
 * menu state is rebuilt from the owner's 5-minute screen recording of the real app.
 * All Arabic strings are the exact strings seen in the recording (kept identical to the
 * overlay dictionary keys where they exist).
 *
 * Accessibility structure deliberately mirrors the real app: labelled containers
 * (contentDescription) carry the text for cards/rows/title bars while the visible TextViews
 * inside them are marked not-important-for-accessibility; icons are squarish text-free child
 * nodes. Form labels are real a11y text nodes like in the real app.
 */
public class MainActivity extends Activity {
    static final int CREAM = Color.rgb(255, 253, 248);
    static final int GOLD = Color.rgb(200, 169, 106);
    static final int GOLD_SOFT = Color.rgb(247, 240, 226);
    static final int DARK = Color.rgb(25, 25, 25);
    static final int GREY = Color.rgb(122, 120, 114);
    static final int LINE = Color.rgb(233, 229, 221);
    static final int HEADER_GREY = Color.rgb(122, 126, 122);
    static final int RED = Color.rgb(196, 60, 50);
    static final int GREEN = Color.rgb(64, 150, 80);
    static final int BLUE = Color.rgb(70, 120, 190);

    FrameLayout root;
    FrameLayout content;
    View dim;
    LinearLayout drawer;
    boolean drawerOpen = false;
    View modal = null;
    Deque<Runnable> backStack = new ArrayDeque<>();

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
        goHome();
    }

    // ---------- navigation ----------

    Runnable currentPage = null;

    void go(Runnable page) {
        if (currentPage != null) backStack.push(currentPage);
        currentPage = page;
        closeModal();
        page.run();
    }

    void goHome() {
        backStack.clear();
        currentPage = this::buildHome;
        closeModal();
        buildHome();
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
            case "back": { Path pt = new Path(); pt.moveTo(m, m); pt.lineTo(s - m, s / 2f); pt.lineTo(m, s - m); c.drawPath(pt, p); break; }
            case "chev": { Path pt = new Path(); pt.moveTo(m, s * 0.36f); pt.lineTo(s / 2f, s * 0.64f); pt.lineTo(s - m, s * 0.36f); c.drawPath(pt, p); break; }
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
            case "pin":
                c.drawArc(new RectF(m, m, s - m, s * 0.68f), 180, 180, false, p);
                c.drawLine(m, s * 0.42f, s / 2f, s - m, p);
                c.drawLine(s - m, s * 0.42f, s / 2f, s - m, p);
                break;
            case "phone":
                c.drawArc(new RectF(m, m, s - m, s - m), 200, 140, false, p);
                c.drawLine(s * 0.72f, s * 0.72f, s - m * 0.6f, s - m * 0.6f, p);
                break;
            case "mail":
                c.drawRoundRect(new RectF(m, m * 1.6f, s - m, s - m * 1.4f), s * 0.06f, s * 0.06f, p);
                c.drawLine(m, m * 1.7f, s / 2f, s * 0.56f, p);
                c.drawLine(s - m, m * 1.7f, s / 2f, s * 0.56f, p);
                break;
            case "globe":
                c.drawCircle(s / 2f, s / 2f, s / 2f - m, p);
                c.drawLine(m, s / 2f, s - m, s / 2f, p);
                c.drawArc(new RectF(s * 0.28f, m, s * 0.72f, s - m), -90, 180, false, p);
                c.drawArc(new RectF(s * 0.28f, m, s * 0.72f, s - m), 90, 180, false, p);
                break;
            case "headset":
                c.drawArc(new RectF(m, m, s - m, s - m * 0.6f), 180, 180, false, p);
                c.drawLine(m, s * 0.5f, m, s * 0.72f, p);
                c.drawLine(s - m, s * 0.5f, s - m, s * 0.72f, p);
                break;
            case "filter":
                c.drawLine(m, m * 1.4f, s - m, m * 1.4f, p);
                c.drawLine(s * 0.32f, s / 2f, s * 0.68f, s / 2f, p);
                c.drawLine(s * 0.42f, s - m * 1.4f, s * 0.58f, s - m * 1.4f, p);
                break;
            case "more":
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) c.drawCircle(m + i * (s - 2 * m) / 2f, s / 2f, s * 0.06f, p);
                break;
            case "close":
                c.drawLine(m, m, s - m, s - m, p);
                c.drawLine(s - m, m, m, s - m, p);
                break;
            case "plus": {
                Path pt = new Path(); pt.addCircle(s / 2f, s / 2f, s / 2f - m, Path.Direction.CW);
                c.drawPath(pt, p);
                c.drawLine(s / 2f, s * 0.3f, s / 2f, s * 0.7f, p);
                c.drawLine(s * 0.3f, s / 2f, s * 0.7f, s / 2f, p);
                break; }
            case "info":
                c.drawCircle(s / 2f, s / 2f, s / 2f - m, p);
                p.setStyle(Paint.Style.FILL); c.drawCircle(s / 2f, s * 0.32f, s * 0.045f, p);
                c.drawLine(s / 2f, s * 0.44f, s / 2f, s * 0.7f, p);
                break;
            case "logout":
                c.drawArc(new RectF(m, m, s - m, s - m), 300, 300, false, p);
                c.drawLine(s / 2f, s / 2f, s - m * 0.4f, s / 2f, p);
                c.drawLine(s * 0.72f, s * 0.38f, s - m * 0.4f, s / 2f, p);
                c.drawLine(s * 0.72f, s * 0.62f, s - m * 0.4f, s / 2f, p);
                break;
            case "camera":
                c.drawRoundRect(new RectF(m, s * 0.3f, s - m, s - m), s * 0.08f, s * 0.08f, p);
                c.drawCircle(s / 2f, s * 0.56f, s * 0.16f, p);
                break;
            default:
                c.drawCircle(s / 2f, s / 2f, s / 2f - m, p);
        }
        return new BitmapDrawable(getResources(), bmp);
    }

    ImageView iconView(String kind, int sizeDp, int color, View.OnClickListener onClick) {
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(icon(kind, sizeDp, color));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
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

    View vspace(int h) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h))); return v; }

    GradientDrawable rounded(int color, float rDp, boolean stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(rDp));
        if (stroke) g.setStroke(dp(0.8f), LINE);
        return g;
    }

    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }

    // ---------- top bar (labelled container + icon children, like the real app) ----------

    LinearLayout topBar(String title, boolean withBack) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(CREAM);
        bar.setContentDescription(title);
        bar.setPadding(dp(14), 0, dp(14), 0);
        bar.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(56)));
        if (withBack) {
            bar.addView(iconView("back", 20, DARK, v -> onBackPressed()));
            bar.addView(hspace(10, 0));
        } else {
            bar.addView(iconView("menu", 21, DARK, v -> toggleDrawer()));
            bar.addView(hspace(10, 0));
        }
        bar.addView(vis(title, 16, DARK, Typeface.BOLD, Gravity.RIGHT));
        bar.addView(hspace(0, 1f));
        bar.addView(iconView("bell", 22, GREY, v -> go(this::buildNotifications)));
        return bar;
    }

    LinearLayout pageShell(String title, boolean withBack) {
        content.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(CREAM);
        col.addView(topBar(title, withBack));
        content.addView(col);
        return col;
    }

    void scrollInto(LinearLayout col, LinearLayout body) {
        View pad = new View(this);
        pad.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(320))); // force scrollability
        body.addView(pad);
        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    }

    LinearLayout bodyCol() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(6), dp(12), dp(12));
        return body;
    }

    // ---------- home (three sections; from recording frames f0001-f0060) ----------

    void buildHome() {
        LinearLayout col = pageShell("الرئيسية", false);
        LinearLayout body = bodyCol();
        body.addView(section("الاستئذانات", new String[][]{
            {"إذن مراجعة طبية", "med"}, {"اذن رسمي", "bag"}, {"اذن خاص", "clock"}}));
        body.addView(section("الإجازات", new String[][]{
            {"اجازة دورية", "bag"}, {"اجازة طارئة", "bed"}}));
        body.addView(section("الشهادات", new String[][]{
            {"شهادة استمرارية تحويل الراتب", "doc"}, {"شهادة تفصيل الراتب", "doc"}, {"شهادة التدرج الوظيفى", "doc"}}));
        scrollInto(col, body);
    }

    LinearLayout section(String name, String[][] cards) {
        LinearLayout sec = new LinearLayout(this);
        sec.setOrientation(LinearLayout.VERTICAL);
        sec.setContentDescription(name); // heading node: big container, own text, children
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        sec.setLayoutParams(lp);
        TextView h = vis(name, 17, DARK, Typeface.BOLD, Gravity.RIGHT);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.setMargins(dp(4), dp(8), dp(4), dp(10));
        h.setLayoutParams(hlp);
        sec.addView(h);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] cd : cards) row.addView(card(cd[0], cd[1]));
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
        c.setOnClickListener(v -> onCardTap(labelText));
        c.addView(iconView(iconKind, 44, GOLD, null));
        TextView t = vis(labelText, 12, DARK, Typeface.NORMAL, Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(8);
        t.setLayoutParams(tlp);
        c.addView(t);
        return c;
    }

    void onCardTap(String labelText) {
        switch (labelText) {
            case "اذن خاص": go(() -> buildPermissionForm("private")); break;
            case "اذن رسمي": go(() -> buildPermissionForm("official")); break;
            case "إذن مراجعة طبية": go(() -> buildPermissionForm("medical")); break;
            case "اجازة طارئة": go(this::buildEmergencyLeaveForm); break;
            case "اجازة دورية": go(this::buildRegularLeaveForm); break;
            default: go(this::buildCertPicker); break; // any certificate card -> certificate type picker
        }
    }

    // ---------- drawer (full menu from recording f0150-f0250) ----------

    void buildDrawer() {
        drawer = new LinearLayout(this);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackgroundColor(Color.WHITE);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(HEADER_GREY);
        head.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout headText = new LinearLayout(this);
        headText.setOrientation(LinearLayout.VERTICAL);
        headText.addView(label("مستخدم تجريبي", 15, Color.WHITE, Typeface.BOLD));
        TextView org = label("الهيئة العامة لشئون ذوي الإعاقة", 10, DARK, Typeface.NORMAL);
        org.setBackground(rounded(Color.WHITE, 10, false));
        org.setPadding(dp(8), dp(3), dp(8), dp(3));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-2, -2);
        olp.setMargins(0, dp(5), 0, dp(5));
        org.setLayoutParams(olp);
        headText.addView(org);
        headText.addView(label("موظف تجريبي - بيانات وهمية للاختبار", 10, Color.rgb(235, 233, 228), Typeface.NORMAL));
        head.addView(headText, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView logo = iconView("star", 40, Color.WHITE, null);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(44), dp(44));
        llp.setMarginStart(dp(10));
        logo.setLayoutParams(llp);
        logo.setBackground(rounded(Color.WHITE, 10, false));
        head.addView(logo);
        drawer.addView(head);

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        addRow(rows, "الرئيسية", "menu", null, this::goHome);
        addRow(rows, "البحث", "search", null, () -> toast("البحث"));
        addRow(rows, "بياناتي", "user", null, this::buildMyData);
        addRow(rows, "استئذاناتي", "clock", new String[][]{
            {"طلب استئذان", "permTypePicker"}, {"طلبات الاستئذان", "permList"}}, null);
        addRow(rows, "مهمة رسمية", "bag", new String[][]{
            {"طلب مهمة رسمية", "missionForm"}, {"طلبات المهام الرسمية", "missionList"}}, null);
        addRow(rows, "إجازاتي", "cal", new String[][]{
            {"طلب إجازة", "leaveTypePicker"}, {"طلبات الإجازات", "leaveList"},
            {"رصيد الإجازات", "leaveBalance"}, {"تفاصيل الإجازات المعتمدة", "leaveDetail"}}, null);
        addRow(rows, "استبدال الاجازات", "doc", new String[][]{
            {"طلب استبدال", "swapForm"}, {"طلبات \"استبدال\"", "swapList"}}, null);
        addRow(rows, "النماذج الإلكترونية", "doc", new String[][]{
            {"طلب نموذج إلكتروني", "eformForm"}, {"طلبات النماذج الإلكترونية", "eformList"}}, null);
        addRow(rows, "الشهادات", "doc", new String[][]{
            {"طلب شهادة", "certPicker"}, {"طلبات الشهادات", "certList"}}, null);
        addRow(rows, "الاقتراحات و الاستفسارات", "star", new String[][]{
            {"تقديم اقتراح او استفسار", "suggestForm"}, {"متابعة طلبات الاقتراحات والاستفسارات", "suggestList"}}, null);
        addRow(rows, "الحضور والانصراف", "cal", null, this::buildAttendance);
        addRow(rows, "الاعتمادات", "doc", null, this::buildApprovals);
        addRow(rows, "مهامي الوظيفية", "doc", null, () -> buildSimplePage("مهامي الوظيفية"));
        addRow(rows, "الاشعارات", "bell", null, this::buildNotifications);
        addRow(rows, "إشعارات سجل الإنجاز", "bell", null, () -> buildSimplePage("إشعارات سجل الإنجاز"));
        addRow(rows, "إتصل بنا", "headset", null, this::buildContact);
        addRow(rows, "تسجيل الخروج", "logout", null, this::showLogoutDialog);

        ScrollView sv = new ScrollView(this);
        sv.addView(rows);
        drawer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    }

    void addRow(LinearLayout parent, String labelText, String iconKind, String[][] children, Runnable nav) {
        boolean isLogout = labelText.equals("تسجيل الخروج");
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setContentDescription(labelText); // row: label + squarish text-free children
        r.setPadding(dp(16), 0, dp(16), 0);
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(52)));
        r.setBackgroundColor(Color.WHITE);

        TextView t = vis(labelText, 14, isLogout ? RED : DARK, Typeface.BOLD, Gravity.RIGHT);
        LinearLayout sub = new LinearLayout(this);
        sub.setOrientation(LinearLayout.VERTICAL);
        sub.setVisibility(View.GONE);
        ImageView chev = children != null ? iconView("chev", 18, GREY, null) : null;

        r.addView(iconView(iconKind, 22, isLogout ? RED : GREY, null));
        r.addView(hspace(12, 0));
        r.addView(t);
        r.addView(hspace(0, 1f));
        if (chev != null) r.addView(chev);

        r.setOnClickListener(v -> {
            if (children == null) { closeDrawer(); if (nav != null) { Runnable p = nav; go(p); } return; }
            boolean open = sub.getVisibility() == View.VISIBLE;
            sub.setVisibility(open ? View.GONE : View.VISIBLE);
            r.setBackgroundColor(open ? Color.WHITE : GOLD); // expanded gold row
            t.setTextColor(open ? DARK : Color.WHITE);
            if (chev != null) chev.setRotation(open ? 0 : 180);
        });

        parent.addView(r);
        View div = new View(this);
        div.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(0.8f)));
        div.setBackgroundColor(LINE);
        parent.addView(div);
        if (children != null) {
            for (String[] ch : children) {
                LinearLayout sr = new LinearLayout(this);
                sr.setOrientation(LinearLayout.HORIZONTAL);
                sr.setGravity(Gravity.CENTER_VERTICAL);
                sr.setContentDescription(ch[0]);
                sr.setPadding(dp(16), 0, dp(16), 0);
                sr.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(44)));
                sr.addView(vis(ch[0], 13, DARK, Typeface.NORMAL, Gravity.RIGHT));
                sr.setOnClickListener(v -> { closeDrawer(); go(pageFor(ch[1])); });
                sub.addView(sr);
            }
            parent.addView(sub);
        }
    }

    Runnable pageFor(String key) {
        switch (key) {
            case "permTypePicker": return this::buildPermissionTypePicker;
            case "permList": return () -> buildListPage("طلبات الاستئذان", new String[]{"الموافق عليها", "تحت الدراسة", "المرفوضة"});
            case "missionForm": return this::buildMissionForm;
            case "missionList": return () -> buildListPage("طلبات المهام الرسمية", new String[]{"الموافق عليها", "تحت الدراسة", "المرفوضة"});
            case "leaveTypePicker": return this::buildLeaveTypePicker;
            case "leaveList": return () -> buildListPage("طلبات الإجازات", new String[]{"الموافق عليها", "تحت الدراسة", "المرفوضة"});
            case "leaveBalance": return () -> buildSimplePage("رصيد الإجازات");
            case "leaveDetail": return () -> buildListPage("تفاصيل الإجازات المعتمدة", new String[]{"الموافق عليها", "تحت الدراسة"});
            case "swapForm": return () -> buildListPage("طلب استبدال", new String[]{"طلب جديد", "تحت الدراسة"});
            case "swapList": return () -> buildListPage("طلبات \"استبدال\"", new String[]{"الموافق عليها", "تحت الدراسة", "المرفوضة"});
            case "eformForm": return () -> buildSimplePage("طلب نموذج إلكتروني");
            case "eformList": return () -> buildListPage("طلبات النماذج الإلكترونية", new String[]{"الموافق عليها", "تحت الدراسة", "المرفوضة"});
            case "certPicker": return this::buildCertPicker;
            case "certList": return this::buildCertRequests;
            case "suggestForm": return this::buildSuggestionForm;
            case "suggestList": return () -> buildListPage("متابعة طلبات الاقتراحات والاستفسارات", new String[]{"طلب جديد", "تحت الدراسة", "تم حل الطلب"});
            default: return this::buildHome;
        }
    }

    void toggleDrawer() { if (drawerOpen) closeDrawer(); else openDrawer(); }
    void openDrawer() { drawerOpen = true; drawer.setVisibility(View.VISIBLE); dim.setVisibility(View.VISIBLE); }
    void closeDrawer() { drawerOpen = false; drawer.setVisibility(View.GONE); dim.setVisibility(View.GONE); }

    // ---------- بياناتي (my data; recording f0030) ----------

    void buildMyData() {
        LinearLayout col = pageShell("بياناتي", true);
        LinearLayout body = bodyCol();

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackground(rounded(Color.WHITE, 14, true));
        head.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.addView(label("مستخدم تجريبي", 15, GOLD, Typeface.BOLD));
        ht.addView(label("الهيئة العامة لشئون ذوي الإعاقة", 11, GREY, Typeface.NORMAL));
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(iconView("user", 34, GOLD, null));
        body.addView(head);
        body.addView(vspace(14));

        body.addView(dataRow("البيانات الشخصية", "user"));
        body.addView(dataRow("بيانات الاتصال", "phone"));
        body.addView(dataRow("البيانات الوظيفية", "bag"));
        body.addView(dataRow("البيانات المالية", "doc"));
        scrollInto(col, body);
    }

    LinearLayout dataRow(String labelText, String iconKind) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setContentDescription(labelText);
        r.setBackground(rounded(Color.WHITE, 12, true));
        r.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(56));
        lp.bottomMargin = dp(10);
        r.setLayoutParams(lp);
        r.addView(iconView("back", 16, GREY, null)); // left chevron
        r.addView(hspace(0, 1f));
        r.addView(vis(labelText, 14, DARK, Typeface.NORMAL, Gravity.RIGHT));
        r.addView(hspace(12, 0));
        r.addView(iconView(iconKind, 22, GOLD, null));
        r.setOnClickListener(v -> toast(labelText));
        return r;
    }

    // ---------- pickers (اختار نوع الإذن / اختار نوع الإجازة) ----------

    void buildPermissionTypePicker() {
        LinearLayout col = pageShell("اختار نوع الإذن", true);
        LinearLayout body = bodyCol();
        TextView h = label("اختار نوع الإذن", 16, DARK, Typeface.BOLD);
        h.setGravity(Gravity.CENTER);
        body.addView(h);
        body.addView(vspace(10));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(card("إذن مراجعة طبية", "med"));
        row.addView(card("اذن رسمي", "bag"));
        row.addView(card("اذن خاص", "clock"));
        body.addView(row);
        scrollInto(col, body);
    }

    void buildLeaveTypePicker() {
        LinearLayout col = pageShell("اختار نوع الإجازة", true);
        LinearLayout body = bodyCol();
        TextView h = label("اختار نوع الإجازة", 16, DARK, Typeface.BOLD);
        h.setGravity(Gravity.CENTER);
        body.addView(h);
        body.addView(vspace(10));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(card("اجازة طارئة", "bed"));
        row.addView(card("اجازة دورية", "bag"));
        body.addView(row);
        scrollInto(col, body);
    }

    // ---------- permission forms (private / official / medical; recording f0060-f0120) ----------

    void buildPermissionForm(String kind) {
        String title;
        if (kind.equals("official")) title = "طلب اذن رسمي";
        else if (kind.equals("medical")) title = "طلب اذن مراجعة طبية";
        else title = "طلب اذن خاص";

        LinearLayout col = pageShell(title, true);
        LinearLayout body = bodyCol();

        if (kind.equals("private")) {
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
            hr.addView(vis("الاستئذانات (اذن وقت قصير)", 16, DARK, Typeface.BOLD, Gravity.RIGHT));
            hr.addView(hspace(0, 1f));
            sum.addView(hr);
            sum.addView(vspace(12));
            sum.addView(infoRow("عدد الأذونات المتبقية:", "3"));
            sum.addView(vspace(8));
            sum.addView(infoRow("مدة الأذونات المتبقية:", "09:34"));
            body.addView(sum);
            body.addView(vspace(16));
        }

        body.addView(label("التاريخ", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dateField());
        body.addView(vspace(14));

        body.addView(label("سبب الاستئذان", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dropdownBox("إختر سبب الاستئذان"));
        body.addView(vspace(14));

        body.addView(label("نوع البصمة", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dropdownBox("اختر نوع البصمة"));
        body.addView(vspace(14));

        body.addView(notesField("أدخل الملاحظات"));
        body.addView(vspace(12));
        body.addView(attachBox());
        body.addView(vspace(18));
        body.addView(submitButton());
        scrollInto(col, body);
    }

    // ---------- official mission form (طلب مهمة رسمية; recording f0130-f0150) ----------

    void buildMissionForm() {
        LinearLayout col = pageShell("طلب مهمة رسمية", true);
        LinearLayout body = bodyCol();

        body.addView(label("نوع الإعفاء", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dropdownBox("إعفاء من بصمة الحضور فقط"));
        body.addView(vspace(14));

        body.addView(label("سبب الإعفاء", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dropdownBox("إختر سبب الإعفاء"));
        body.addView(vspace(14));

        body.addView(label("من تاريخ", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dateField());
        body.addView(vspace(14));

        body.addView(label("إلى تاريخ", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dateField());
        body.addView(vspace(14));

        body.addView(label("أيام", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        LinearLayout radios = new LinearLayout(this);
        radios.setOrientation(LinearLayout.HORIZONTAL);
        radios.addView(radioRow("أيام محددة", false));
        radios.addView(hspace(20, 0));
        radios.addView(radioRow("جميع الايام", true));
        body.addView(radios);
        body.addView(vspace(14));

        body.addView(notesField("أدخل الملاحظات"));
        body.addView(vspace(18));
        body.addView(submitButton());
        scrollInto(col, body);
    }

    LinearLayout radioRow(String labelText, boolean selected) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setContentDescription(labelText);
        TextView dot = vis(selected ? "◉" : "○", 16, selected ? GOLD : GREY, Typeface.NORMAL, Gravity.CENTER);
        r.addView(vis(labelText, 14, DARK, Typeface.NORMAL, Gravity.RIGHT));
        r.addView(hspace(8, 0));
        r.addView(dot);
        r.setOnClickListener(v -> toast(labelText));
        return r;
    }

    // ---------- leave forms (طلب إجازة طارئة / طلب إجازة دورية; recording f0160-f0190) ----------

    void buildEmergencyLeaveForm() {
        LinearLayout col = pageShell("طلب إجازة طارئة", true);
        LinearLayout body = bodyCol();
        body.addView(balanceCard("الإجازات الطارئة", "bed", "6"));
        body.addView(vspace(16));
        body.addView(label("التاريخ", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dateField());
        body.addView(vspace(14));
        body.addView(notesField("أدخل الملاحظات"));
        body.addView(vspace(12));
        body.addView(attachBox());
        body.addView(vspace(18));
        body.addView(submitButton());
        scrollInto(col, body);
    }

    void buildRegularLeaveForm() {
        LinearLayout col = pageShell("طلب إجازة دورية", true);
        LinearLayout body = bodyCol();
        body.addView(balanceCard("الإجازات الدورية", "bag", "19"));
        body.addView(vspace(16));
        body.addView(label("من تاريخ", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dateField());
        body.addView(vspace(14));
        body.addView(label("إلى تاريخ", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dateField());
        body.addView(vspace(14));
        body.addView(label("سبب الإجازة", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dropdownBox("إختر سبب الإجازة"));
        body.addView(vspace(18));
        Button next = new Button(this);
        next.setText("التالي");
        next.setTextColor(Color.WHITE);
        next.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        next.setBackground(rounded(GOLD, 24, false));
        next.setOnClickListener(v -> toast("التالي"));
        body.addView(next, new LinearLayout.LayoutParams(-1, dp(52)));
        scrollInto(col, body);
    }

    LinearLayout balanceCard(String title, String iconKind, String balance) {
        LinearLayout sum = new LinearLayout(this);
        sum.setOrientation(LinearLayout.VERTICAL);
        sum.setBackground(rounded(Color.WHITE, 14, true));
        sum.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout hr = new LinearLayout(this);
        hr.setOrientation(LinearLayout.HORIZONTAL);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        hr.setContentDescription(title);
        hr.addView(iconView(iconKind, 24, GOLD, null));
        hr.addView(hspace(10, 0));
        hr.addView(vis(title, 16, DARK, Typeface.BOLD, Gravity.RIGHT));
        hr.addView(hspace(0, 1f));
        sum.addView(hr);
        sum.addView(vspace(12));
        sum.addView(infoRow("الرصيد الحالي", balance));
        return sum;
    }

    // ---------- shared form widgets ----------

    LinearLayout infoRow(String labelText, String value) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(label(labelText, 14, DARK, Typeface.NORMAL));
        r.addView(hspace(0, 1f));
        r.addView(label(value, 14, DARK, Typeface.BOLD));
        return r;
    }

    LinearLayout dropdownBox(String placeholder) {
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.HORIZONTAL);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setContentDescription(placeholder); // row with squarish text-free icon child
        f.setBackground(rounded(Color.WHITE, 12, true));
        f.setPadding(dp(14), 0, dp(14), 0);
        f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(50)));
        f.setOnClickListener(v -> toast(placeholder));
        // Real app layout: text at the RIGHT, chevron at the LEFT (was reversed, which made the
        // overlay anchor on the chevron side and leave the Arabic text uncovered).
        f.addView(vis(placeholder, 14, GREY, Typeface.NORMAL, Gravity.RIGHT));
        f.addView(hspace(0, 1f));
        f.addView(iconView("chev", 18, GREY, null));
        return f;
    }

    LinearLayout dateField() {
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.HORIZONTAL);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setContentDescription("إختر التاريخ");
        f.setBackground(rounded(Color.WHITE, 12, true));
        f.setPadding(dp(14), 0, dp(14), 0);
        f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(50)));
        TextView shown = vis("إختر التاريخ", 14, GREY, Typeface.NORMAL, Gravity.RIGHT);
        f.addView(shown); // RTL: first child sits at the right, like the real app
        f.addView(hspace(0, 1f));
        f.addView(iconView("close", 16, GREY, v -> {
            shown.setText("إختر التاريخ");
            shown.setTextColor(GREY);
            f.setContentDescription("إختر التاريخ");
        }));
        f.addView(hspace(10, 0));
        f.addView(iconView("cal", 22, GREY, null));
        f.setOnClickListener(v -> showDatePicker(shown, f));
        return f;
    }

    LinearLayout notesField(String hint) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(label(hint, 13, DARK, Typeface.NORMAL));
        wrap.addView(vspace(6));
        EditText notes = new EditText(this);
        notes.setHint(hint);
        notes.setHintTextColor(GREY);
        notes.setGravity(Gravity.RIGHT | Gravity.TOP);
        notes.setBackground(rounded(Color.WHITE, 12, true));
        notes.setMinHeight(dp(80));
        notes.setPadding(dp(14), dp(10), dp(14), dp(10));
        wrap.addView(notes, new LinearLayout.LayoutParams(-1, -2));
        return wrap;
    }

    LinearLayout attachBox() {
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.HORIZONTAL);
        f.setGravity(Gravity.CENTER);
        f.setContentDescription("إضافة مرفقات");
        f.setBackground(rounded(GOLD_SOFT, 12, true));
        f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(54)));
        f.setOnClickListener(v -> toast("إضافة مرفقات"));
        f.addView(vis("إضافة مرفقات", 14, GOLD, Typeface.BOLD, Gravity.CENTER));
        f.addView(hspace(8, 0));
        f.addView(iconView("plus", 20, GOLD, null));
        return f;
    }

    Button submitButton() {
        Button submit = new Button(this);
        submit.setText("تقديم الطلب");
        submit.setTextColor(Color.WHITE);
        submit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        submit.setBackground(rounded(GOLD, 24, false));
        submit.setOnClickListener(v -> toast("تم (تجريبي)"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
        submit.setLayoutParams(lp);
        return submit;
    }

    // ---------- date picker dialog (recording f0096) ----------

    static final String[] AR_DIGITS = {"٠","١","٢","٣","٤","٥","٦","٧","٨","٩"};
    static final String[] WEEKDAYS_MINI = {"س","ح","ن","ث","ر","خ","ج"}; // RTL: Sat..Fri

    String arNum(int n) {
        if (n < 10) return AR_DIGITS[n];
        return AR_DIGITS[n / 10] + AR_DIGITS[n % 10];
    }

    void showDatePicker(TextView target, LinearLayout field) {
        showModal("اختيار التاريخ", (box) -> {
            // big selected date line
            TextView big = label("الجمعة، 4 ديسمبر", 20, DARK, Typeface.BOLD);
            big.setGravity(Gravity.RIGHT);
            box.addView(big);
            box.addView(vspace(10));

            // month nav row: <  ديسمبر 2026  >
            LinearLayout nav = new LinearLayout(this);
            nav.setOrientation(LinearLayout.HORIZONTAL);
            nav.setGravity(Gravity.CENTER_VERTICAL);
            nav.addView(iconView("back", 16, GREY, v -> toast("الشهر السابق")));
            nav.addView(hspace(0, 1f));
            TextView month = label("ديسمبر 2026", 15, DARK, Typeface.BOLD);
            month.setGravity(Gravity.CENTER);
            nav.addView(month);
            nav.addView(hspace(0, 1f));
            ImageView fwd = iconView("back", 16, GREY, v -> toast("الشهر التالي"));
            fwd.setRotation(180);
            nav.addView(fwd);
            box.addView(nav);
            box.addView(vspace(8));

            // weekday header row (RTL: س ح ن ث ر خ ج)
            LinearLayout wk = new LinearLayout(this);
            wk.setOrientation(LinearLayout.HORIZONTAL);
            for (String wd : WEEKDAYS_MINI) {
                TextView w = vis(wd, 12, GREY, Typeface.NORMAL, Gravity.CENTER);
                w.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                wk.addView(w);
            }
            box.addView(wk);

            // day grid: December 2026 (1st = Tuesday => column index 3 RTL)
            final int[] picked = {4};
            final TextView[][] cells = new TextView[5][7];
            int day = 1;
            for (int r = 0; r < 5; r++) {
                LinearLayout rowV = new LinearLayout(this);
                rowV.setOrientation(LinearLayout.HORIZONTAL);
                for (int cIdx = 0; cIdx < 7; cIdx++) {
                    TextView cell = vis("", 14, DARK, Typeface.NORMAL, Gravity.CENTER);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(38), 1f);
                    clp.setMargins(dp(1), dp(1), dp(1), dp(1));
                    cell.setLayoutParams(clp);
                    if ((r == 0 && cIdx < 3) || day > 31) {
                        // blank
                    } else {
                        final int d = day;
                        cell.setText(arNum(d));
                        cell.setOnClickListener(v -> {
                            picked[0] = d;
                            String[] names = {"السبت","الأحد","الاثنين","الثلاثاء","الأربعاء","الخميس","الجمعة"};
                            big.setText(names[(d + 2) % 7] + "، " + d + " ديسمبر");
                            repaintDayCells(cells, d);
                        });
                        cells[r][cIdx] = cell;
                        day++;
                    }
                    rowV.addView(cell);
                }
                box.addView(rowV);
            }
            repaintDayCells(cells, 4);

            // buttons: إلغاء / موافق
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            btns.setGravity(Gravity.LEFT);
            TextView cancel = label("إلغاء", 14, GREY, Typeface.NORMAL);
            cancel.setPadding(dp(14), dp(10), dp(14), dp(10));
            cancel.setOnClickListener(v -> closeModal());
            TextView ok = label("موافق", 14, GOLD, Typeface.BOLD);
            ok.setPadding(dp(14), dp(10), dp(14), dp(10));
            ok.setOnClickListener(v -> {
                target.setText("2026 / 12 / " + picked[0]);
                target.setTextColor(DARK);
                field.setContentDescription("2026 / 12 / " + picked[0]);
                closeModal();
            });
            btns.addView(ok);
            btns.addView(cancel);
            box.addView(btns);
        });
    }

    void repaintDayCells(TextView[][] cells, int sel) {
        for (TextView[] row : cells) {
            for (TextView cell : row) {
                if (cell == null || cell.getText().length() == 0) continue;
                boolean isSel = false;
                for (int d = 1; d <= 31; d++) if (cell.getText().toString().equals(arNum(d)) && d == sel) isSel = true;
                if (isSel) { cell.setBackground(rounded(GOLD, 19, false)); cell.setTextColor(Color.WHITE); }
                else { cell.setBackground(null); cell.setTextColor(DARK); }
            }
        }
    }

    // ---------- modal plumbing ----------

    interface ModalFiller { void fill(LinearLayout box); }

    void showModal(String title, ModalFiller filler) {
        closeModal();
        content.setVisibility(View.INVISIBLE); // a11y include-not-important bypasses importance flags
        drawer.setVisibility(View.INVISIBLE);
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(140, 0, 0, 0));
        overlay.setOnClickListener(v -> closeModal());

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(rounded(Color.WHITE, 16, false));
        box.setPadding(dp(18), dp(16), dp(18), dp(10));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        blp.setMargins(dp(26), 0, dp(26), 0);
        box.setLayoutParams(blp);
        box.setClickable(true);

        TextView t = label(title, 16, DARK, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        box.addView(vspace(10));
        filler.fill(box);

        overlay.addView(box);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        modal = overlay;
    }

    void closeModal() {
        if (modal != null) { root.removeView(modal); modal = null; }
        content.setVisibility(View.VISIBLE);
        if (drawerOpen) drawer.setVisibility(View.VISIBLE);
    }

    // ---------- generic list page with tabs + empty state (recording f0079 etc.) ----------

    void buildListPage(String title, String[] tabs) {
        LinearLayout col = pageShell(title, true);
        LinearLayout body = bodyCol();
        body.addView(tabRow(tabs));
        body.addView(vspace(30));
        body.addView(emptyState("لا يوجد نتائج بحثية"));
        scrollInto(col, body);
    }

    LinearLayout tabRow(String[] tabs) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackground(rounded(Color.WHITE, 24, true));
        row.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (int i = 0; i < tabs.length; i++) {
            final boolean sel = i == 0;
            TextView t = label(tabs[i], 13, sel ? Color.WHITE : GREY, sel ? Typeface.BOLD : Typeface.NORMAL);
            t.setGravity(Gravity.CENTER);
            if (sel) t.setBackground(rounded(GOLD, 20, false));
            t.setPadding(0, dp(8), 0, dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            t.setLayoutParams(lp);
            final String tabName = tabs[i];
            t.setOnClickListener(v -> toast(tabName));
            row.addView(t);
        }
        return row;
    }

    LinearLayout emptyState(String msg) {
        LinearLayout e = new LinearLayout(this);
        e.setOrientation(LinearLayout.VERTICAL);
        e.setGravity(Gravity.CENTER_HORIZONTAL);
        e.setContentDescription(msg);
        ImageView iv = iconView("doc", 64, Color.rgb(210, 205, 195), null);
        e.addView(iv);
        e.addView(vspace(12));
        TextView t = vis(msg, 14, GREY, Typeface.NORMAL, Gravity.CENTER);
        e.addView(t);
        return e;
    }

    // ---------- certificate type picker (9 cards, 3x3; recording f0100) ----------

    void buildCertPicker() {
        LinearLayout col = pageShell("اختر نوع الشهادة", true);
        LinearLayout body = bodyCol();
        String[][] certs = {
            {"شهادة التدرج الوظيفى", "بيان الحالة الوظيفية والمالية", "بيان الحالة الوظيفية والمالية ( تفصيلي )"},
            {"لمن يهمه الامر (بيانات أساسية)", "لمن يهمه الامر2 (بيانات أساسية للمعينين على عقود)", "شهادة استمرارية تحويل الراتب"},
            {"شهادة تفصيل الراتب", "السيرة الذاتية", "بيان حالة اجتماعية ووظيفية"}
        };
        for (String[] rowCerts : certs) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.bottomMargin = dp(8);
            row.setLayoutParams(rlp);
            for (String cert : rowCerts) {
                LinearLayout c = new LinearLayout(this);
                c.setOrientation(LinearLayout.VERTICAL);
                c.setGravity(Gravity.CENTER);
                c.setContentDescription(cert);
                c.setBackground(rounded(Color.WHITE, 14, true));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1f);
                lp.setMargins(dp(4), 0, dp(4), 0);
                c.setLayoutParams(lp);
                c.setOnClickListener(v -> toast(cert));
                c.addView(iconView("doc", 36, GOLD, null));
                TextView t = vis(cert, 11, DARK, Typeface.NORMAL, Gravity.CENTER);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
                tlp.topMargin = dp(6);
                tlp.setMargins(dp(4), dp(6), dp(4), 0);
                t.setLayoutParams(tlp);
                c.addView(t);
                row.addView(c);
            }
            body.addView(row);
        }
        scrollInto(col, body);
    }

    // ---------- certificate requests with real sample cards (recording f0105) ----------

    void buildCertRequests() {
        LinearLayout col = pageShell("طلبات الشهادات", true);
        // filter icon top-left, under the bar
        LinearLayout body = bodyCol();
        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.addView(iconView("filter", 22, GOLD, v -> toast("تصفية")));
        filterRow.addView(hspace(0, 1f));
        body.addView(filterRow);
        body.addView(vspace(8));
        body.addView(certRequestCard("شهادة استمرارية تحويل الراتب", "الخميس 24-09-2026 11:04:39", "تطبيق سهل", "تم الإصدار", GREEN, "تحميل الشهادة"));
        body.addView(certRequestCard("شهادة تفصيل الراتب", "الأربعاء 02-12-2026 09:12:05", "الهواتف الذكية", "طلب جديد", BLUE, "إتمام الدفع"));
        body.addView(certRequestCard("بيان الحالة الوظيفية والمالية", "الأحد 29-11-2026 13:45:20", "الهواتف الذكية", "مسودة", GREY, "إتمام الدفع"));
        scrollInto(col, body);
    }

    LinearLayout certRequestCard(String name, String date, String source, String status, int statusColor, String action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(Color.WHITE, 14, true));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setContentDescription(name);
        top.addView(iconView("more", 20, GREY, null));
        top.addView(hspace(0, 1f));
        top.addView(vis(name, 14, GOLD, Typeface.BOLD, Gravity.RIGHT));
        card.addView(top);
        card.addView(vspace(8));
        card.addView(infoRow("تاريخ الشهادة", date));
        card.addView(vspace(6));
        card.addView(infoRow("مصدر الطلب", source));
        card.addView(vspace(6));

        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.HORIZONTAL);
        st.setGravity(Gravity.CENTER_VERTICAL);
        st.addView(label("حالة الطلب", 14, DARK, Typeface.NORMAL));
        st.addView(hspace(0, 1f));
        TextView chip = label("● " + status, 13, statusColor, Typeface.BOLD);
        chip.setBackground(rounded(GOLD_SOFT, 12, false));
        chip.setPadding(dp(10), dp(3), dp(10), dp(3));
        st.addView(chip);
        card.addView(st);
        card.addView(vspace(10));

        Button act = new Button(this);
        act.setText(action);
        act.setTextColor(Color.WHITE);
        act.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        act.setBackground(rounded(GOLD, 20, false));
        act.setOnClickListener(v -> toast(action));
        card.addView(act, new LinearLayout.LayoutParams(-1, dp(44)));
        return card;
    }

    // ---------- suggestion form (تقديم اقتراح او استفسار; recording f0203) ----------

    void buildSuggestionForm() {
        LinearLayout col = pageShell("الاقتراحات و الاستفسارات", true);
        LinearLayout body = bodyCol();

        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setContentDescription("الاقتراحات و الاستفسارات خاصة لتطبيق الهواتف فقط");
        banner.setBackground(rounded(GOLD_SOFT, 12, false));
        banner.setPadding(dp(12), dp(10), dp(12), dp(10));
        banner.addView(iconView("info", 18, GOLD, null));
        banner.addView(hspace(8, 0));
        banner.addView(vis("الاقتراحات و الاستفسارات خاصة لتطبيق الهواتف فقط", 12, GOLD, Typeface.NORMAL, Gravity.RIGHT));
        body.addView(banner);
        body.addView(vspace(14));

        body.addView(label("رقم الموبايل", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(iconField("ادخل رقم الموبايل", "phone"));
        body.addView(vspace(4));
        TextView counter = label("0/8", 11, GREY, Typeface.NORMAL);
        counter.setGravity(Gravity.LEFT);
        body.addView(counter);
        body.addView(vspace(10));

        body.addView(label("البريد الالكتروني", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(iconField("البريد الالكتروني", "mail"));
        body.addView(vspace(12));

        body.addView(label("نوع التقييم", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dropdownBox("اختر نوع التقييم"));
        body.addView(vspace(12));

        body.addView(label("تصنيف الرسالة", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(dropdownBox("اختر تصنيف الرسالة"));
        body.addView(vspace(12));

        body.addView(label("عنوان الرسالة", 13, DARK, Typeface.NORMAL));
        body.addView(vspace(6));
        body.addView(iconField("عنوان الرسالة", null));
        body.addView(vspace(12));

        body.addView(notesField("نص الرسالة"));
        body.addView(vspace(12));
        body.addView(attachBox());
        body.addView(vspace(18));

        Button send = new Button(this);
        send.setText("إرسال");
        send.setTextColor(Color.WHITE);
        send.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        send.setBackground(rounded(Color.rgb(190, 190, 190), 24, false)); // grey = disabled look
        send.setOnClickListener(v -> toast("إرسال"));
        body.addView(send, new LinearLayout.LayoutParams(-1, dp(52)));
        scrollInto(col, body);
    }

    LinearLayout iconField(String placeholder, String iconKind) {
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.HORIZONTAL);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setContentDescription(placeholder);
        f.setBackground(rounded(Color.WHITE, 12, true));
        f.setPadding(dp(14), 0, dp(14), 0);
        f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(50)));
        f.setOnClickListener(v -> toast(placeholder));
        f.addView(vis(placeholder, 14, GREY, Typeface.NORMAL, Gravity.RIGHT));
        f.addView(hspace(0, 1f));
        if (iconKind != null) f.addView(iconView(iconKind, 20, GREY, null));
        return f;
    }

    // ---------- attendance (الحضور والانصراف; recording f0216/f0235) ----------

    void buildAttendance() {
        LinearLayout col = pageShell("الحضور والانصراف", true);
        LinearLayout body = bodyCol();

        LinearLayout monthBox = new LinearLayout(this);
        monthBox.setOrientation(LinearLayout.HORIZONTAL);
        monthBox.setGravity(Gravity.CENTER_VERTICAL);
        monthBox.setContentDescription("ديسمبر 2026");
        monthBox.setBackground(rounded(Color.WHITE, 12, true));
        monthBox.setPadding(dp(14), 0, dp(14), 0);
        monthBox.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(50)));
        monthBox.addView(vis("ديسمبر 2026", 15, DARK, Typeface.BOLD, Gravity.RIGHT));
        monthBox.addView(hspace(0, 1f));
        monthBox.addView(iconView("close", 16, GREY, v -> toast("مسح")));
        monthBox.addView(hspace(10, 0));
        monthBox.addView(iconView("cal", 22, GOLD, null));
        monthBox.setOnClickListener(v -> showMonthPicker());
        body.addView(monthBox);
        body.addView(vspace(14));

        body.addView(infoRow("بيانات الدوام الحالية", "23.5"));
        body.addView(vspace(8));
        body.addView(infoRow("إجمالي الإجازات خلال الشهر", "0"));
        body.addView(vspace(8));
        body.addView(infoRow("عدد الأذونات المستفدة", "1"));
        body.addView(vspace(8));
        body.addView(infoRow("مدة الأذونات المستفدة", "02:26"));
        body.addView(vspace(14));

        LinearLayout more = new LinearLayout(this);
        more.setOrientation(LinearLayout.HORIZONTAL);
        more.setGravity(Gravity.CENTER);
        more.setContentDescription("تفاصيل الحضور والانصراف");
        more.setBackground(rounded(GOLD, 24, false));
        more.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
        more.setOnClickListener(v -> toast("تفاصيل الحضور والانصراف"));
        more.addView(vis("تفاصيل الحضور والانصراف", 14, Color.WHITE, Typeface.BOLD, Gravity.CENTER));
        more.addView(hspace(8, 0));
        ImageView dots = iconView("more", 18, Color.WHITE, null);
        more.addView(dots);
        body.addView(more);
        body.addView(vspace(14));

        body.addView(dropdownBox("حالة اليوم"));
        body.addView(vspace(12));
        LinearLayout radios = new LinearLayout(this);
        radios.setOrientation(LinearLayout.HORIZONTAL);
        radios.addView(radioRow("التأخير", true));
        radios.addView(hspace(20, 0));
        radios.addView(radioRow("حضور", false));
        body.addView(radios);
        body.addView(vspace(10));
        TextView note = label("(اذن خاص في الانصراف)", 13, GREEN, Typeface.NORMAL);
        note.setGravity(Gravity.RIGHT);
        body.addView(note);
        scrollInto(col, body);
    }

    void showMonthPicker() {
        showModal("2026", (box) -> {
            String[] months = {"يناير","فبراير","مارس","أبريل","مايو","يونيو","يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر"};
            for (int r = 0; r < 3; r++) {
                LinearLayout rowV = new LinearLayout(this);
                rowV.setOrientation(LinearLayout.HORIZONTAL);
                for (int c = 0; c < 4; c++) {
                    String mn = months[r * 4 + c];
                    boolean sel = mn.equals("ديسمبر");
                    TextView cell = label(mn, 13, sel ? Color.WHITE : DARK, sel ? Typeface.BOLD : Typeface.NORMAL);
                    cell.setGravity(Gravity.CENTER);
                    if (sel) cell.setBackground(rounded(GOLD, 18, false));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
                    lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                    cell.setLayoutParams(lp);
                    cell.setOnClickListener(v -> closeModal());
                    rowV.addView(cell);
                }
                box.addView(rowV);
            }
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            btns.setGravity(Gravity.LEFT);
            TextView cancel = label("إلغاء", 14, GREY, Typeface.NORMAL);
            cancel.setPadding(dp(14), dp(10), dp(14), dp(10));
            cancel.setOnClickListener(v -> closeModal());
            TextView ok = label("موافق", 14, GOLD, Typeface.BOLD);
            ok.setPadding(dp(14), dp(10), dp(14), dp(10));
            ok.setOnClickListener(v -> closeModal());
            btns.addView(ok);
            btns.addView(cancel);
            box.addView(btns);
        });
    }

    // ---------- approvals (الاعتمادات; recording f0245) ----------

    void buildApprovals() {
        LinearLayout col = pageShell("الاعتمادات", true);
        LinearLayout body = bodyCol();
        body.addView(tabRow(new String[]{"الكل", "تحت الدراسة", "الموافق عليها", "المرفوضة"}));
        body.addView(vspace(30));
        body.addView(emptyState("لا يوجد نتائج بحثية"));
        scrollInto(col, body);
    }

    // ---------- simple loading/empty pages (مهامي الوظيفية, الإشعارات, ...) ----------

    void buildSimplePage(String title) {
        LinearLayout col = pageShell(title, true);
        LinearLayout body = bodyCol();
        body.addView(vspace(30));
        body.addView(emptyState("لا يوجد نتائج بحثية"));
        scrollInto(col, body);
    }

    void buildNotifications() {
        buildSimplePage("الاشعارات");
    }

    // ---------- contact us (إتصل بنا; recording f0260) ----------

    void buildContact() {
        LinearLayout col = pageShell("إتصل بنا", true);
        LinearLayout body = bodyCol();

        LinearLayout map = new LinearLayout(this);
        map.setGravity(Gravity.CENTER);
        map.setBackground(rounded(Color.rgb(228, 224, 214), 14, false));
        map.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(170)));
        map.setContentDescription("خريطة الموقع");
        map.addView(iconView("pin", 44, RED, null));
        body.addView(map);
        body.addView(vspace(12));

        Button dir = new Button(this);
        dir.setText("عرض الإتجاهات");
        dir.setTextColor(Color.WHITE);
        dir.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        dir.setBackground(rounded(GOLD, 24, false));
        dir.setOnClickListener(v -> toast("عرض الإتجاهات"));
        body.addView(dir, new LinearLayout.LayoutParams(-1, dp(48)));
        body.addView(vspace(14));

        body.addView(contactRow("pin", "الشويخ الإداري - ب - شارع المطار ص.ب 1074: الصفاة - الرمز البريدي 13011 الكويت"));
        body.addView(contactRow("clock", "من الأحد إلى الخميس 8:00ص - 2:30م"));
        body.addView(contactRow("phone", "البدالة +96522333333"));
        body.addView(contactRow("headset", "الرد الفوري 133"));
        body.addView(contactRow("mail", "info@csc.gov.kw"));
        body.addView(contactRow("globe", "portal.csc.gov.kw"));
        body.addView(contactRow("camera", "instagram.com/csc_kw"));
        scrollInto(col, body);
    }

    LinearLayout contactRow(String iconKind, String text) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setContentDescription(text);
        r.setPadding(dp(6), dp(8), dp(6), dp(8));
        TextView t = vis(text, 13, DARK, Typeface.NORMAL, Gravity.RIGHT);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(hspace(10, 0));
        r.addView(iconView(iconKind, 22, GOLD, null));
        r.setOnClickListener(v -> toast(text));
        return r;
    }

    // ---------- logout confirm ----------

    void showLogoutDialog() {
        showModal("تسجيل الخروج", (box) -> {
            TextView q = label("هل أنت متأكد من تسجيل الخروج؟", 14, GREY, Typeface.NORMAL);
            q.setGravity(Gravity.CENTER);
            box.addView(q);
            box.addView(vspace(12));
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            TextView cancel = label("إلغاء", 14, GREY, Typeface.NORMAL);
            cancel.setGravity(Gravity.CENTER);
            cancel.setPadding(dp(10), dp(10), dp(10), dp(10));
            cancel.setOnClickListener(v -> closeModal());
            TextView out = label("تسجيل الخروج", 14, RED, Typeface.BOLD);
            out.setGravity(Gravity.CENTER);
            out.setPadding(dp(10), dp(10), dp(10), dp(10));
            out.setOnClickListener(v -> { closeModal(); toast("تسجيل الخروج"); });
            btns.addView(out, new LinearLayout.LayoutParams(0, -2, 1f));
            btns.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1f));
            box.addView(btns);
        });
    }

    @Override public void onBackPressed() {
        if (modal != null) { closeModal(); return; }
        if (drawerOpen) { closeDrawer(); return; }
        if (!backStack.isEmpty()) {
            currentPage = backStack.pop();
            currentPage.run();
            return;
        }
        super.onBackPressed();
    }
}
