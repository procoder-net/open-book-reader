// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Design tokens + helpers. Visual language: a hand-bound book — teal-green binding, gold leaf, vellum paper.
 * The one signature element is the gilt double rule under headers; everything else stays quiet.
 */
final class UI {
    private UI() { }

    // ---- palette
    static final int BINDING = Color.parseColor("#0F4C45");
    static final int BINDING_DARK = Color.parseColor("#0A3631");
    static final int GILT = Color.parseColor("#B8862B");
    static final int GILT_LIGHT = Color.parseColor("#EAD9A8");
    static final int VELLUM = Color.parseColor("#F6F2E4");
    static final int SURFACE = Color.WHITE;
    static final int INK = Color.parseColor("#1B1F1D");
    static final int MUTED = Color.parseColor("#5E625C");
    static final int RULE = Color.parseColor("#DDD6BE");
    static final int MADDER = Color.parseColor("#9E2A2B");
    // legacy names used across screens
    static final int GREEN = BINDING, GOLD = GILT, CREAM = VELLUM, GREY = MUTED;

    /** Settings: "Larger text and buttons" multiplies every size (1.0 or 1.2). */
    static float scale = 1f;

    static final Typeface SERIF = Typeface.create("serif", Typeface.BOLD);

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    /** App language: 0 = English (default), 1 = Urdu, 2 = both. */
    static int lang = 0;

    static boolean isUrdu() { return lang == 1; }

    /** Gravity for headings: English left, Urdu (and bilingual, Urdu first) right. */
    static int titleGravity() { return lang == 0 ? Gravity.LEFT : Gravity.RIGHT; }

    /** Pick the current language from an "Urdu\nEnglish" pair (blocks separated by a blank line are handled one by one). */
    static String pick(String s) {
        if (s == null) return "";
        if (lang == 2) return s;
        String t = s;
        if (!t.contains("\n") && t.contains(" · ") && hasArabic(t.substring(0, t.indexOf(" · ")))) t = t.replaceFirst(" · ", "\n");
        StringBuilder out = new StringBuilder();
        for (String block : t.split("\n\n", -1)) {
            if (out.length() > 0) out.append("\n\n");
            String[] lines = block.split("\n");
            if (lines.length == 2 && hasArabic(lines[0]) && !hasArabic(lines[1])) out.append(lang == 1 ? lines[0] : lines[1]);
            else out.append(block);
        }
        return out.toString();
    }

    /** One-line label in the current language; both = "Urdu — English". */
    static String inline(String ur, String en) { return lang == 0 ? en : lang == 1 ? ur : ur + " — " + en; }

    /** A paragraph in the current language; both = Urdu paragraph, then English paragraph. */
    static String para(String ur, String en) { return lang == 0 ? en : lang == 1 ? ur : ur + "\n\n" + en; }

    static String pageOf(int n, int total) {
        if (lang == 0) return total > 0 ? "Page " + n + " of " + total : "Page " + n;
        return "صفحہ " + n + (total > 0 ? " / " + total : "");
    }

    static boolean hasArabic(String s) {
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c >= '\u0600' && c <= '\u06FF') return true; }
        return false;
    }

    /** Two-language label: first line (Urdu) full size, second line (English) at 78%. Splits on "\n" or " · ". */
    static CharSequence bi(String s) {
        if (s == null) return "";
        if (lang != 2) return pick(s);
        String t = s;
        if (!t.contains("\n") && t.contains(" · ")) t = t.replaceFirst(" · ", "\n");
        int nl = t.indexOf('\n');
        if (nl < 0) return t;
        SpannableString sp = new SpannableString(t);
        sp.setSpan(new RelativeSizeSpan(0.78f), nl + 1, t.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sp;
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.15f);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static TextView titleText(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color, false);
        t.setTypeface(SERIF);
        return t;
    }

    static GradientDrawable rounded(int fill, int stroke, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1.5f), stroke);
        return g;
    }

    static void ripple(View v, int fill, int stroke) {
        Context c = v.getContext();
        boolean card = fill == SURFACE || fill == Color.WHITE;
        float radius = card ? 20 : 16;
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22000000),
                rounded(fill, card ? 0 : stroke, radius, c), null));
        if (card) v.setElevation(dp(c, 2));
        v.setClickable(true);
        v.setFocusable(true);
    }

    /** Primary (binding), accent (gilt) or secondary (vellum with binding outline) button; bilingual label. */
    static Button button(Context c, String label, int fill, int textColor) {
        Button b = new Button(c);
        b.setAllCaps(false);
        b.setText(bi(label));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19 * scale);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setLineSpacing(0, 1.05f);
        boolean secondary = fill == Color.WHITE || fill == VELLUM;
        b.setTextColor(secondary ? BINDING : (fill == GILT ? INK : textColor));
        b.setMinHeight(dp(c, 64 * scale));
        b.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
        b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000),
                rounded(secondary ? VELLUM : fill, secondary ? BINDING : 0, 16, c), null));
        return b;
    }

    /** Button for the dark reader toolbar: clear with a vellum outline (or gilt text when accent). */
    static Button darkButton(Context c, String label, boolean accent) {
        Button b = button(c, label, BINDING, VELLUM);
        b.setTextColor(accent ? GILT_LIGHT : VELLUM);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF),
                rounded(0x14FFFFFF, 0x66F6F2E4, 16, c), null));
        return b;
    }

    static final int GLASS = 0xE60A3631;

    static LinearLayout.LayoutParams weight(Context c, float w, int marginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, w);
        lp.setMargins(dp(c, marginDp), dp(c, marginDp), dp(c, marginDp), dp(c, marginDp));
        return lp;
    }

    static LinearLayout.LayoutParams full(Context c, int marginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(c, marginDp), dp(c, marginDp), dp(c, marginDp), dp(c, marginDp));
        return lp;
    }

    /** Binding-coloured header with the gilt double rule (the signature element). */
    static LinearLayout header(Activity a, String title, boolean back) {
        LinearLayout h = new LinearLayout(a);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setBackground(giltRuled(a, BINDING));
        h.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 20));
        if (back) {
            TextView b = text(a, "‹", 34, GILT_LIGHT, true);
            b.setContentDescription("Back");
            b.setPadding(dp(a, 4), 0, dp(a, 18), 0);
            b.setOnClickListener(v -> a.finish());
            h.addView(b);
        }
        TextView t = titleText(a, "", 24, VELLUM);
        t.setText(bi(title));
        t.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
        t.setGravity(titleGravity() | Gravity.CENTER_VERTICAL);
        h.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        return h;
    }

    /** Fill with two gold lines at the bottom (3 dp + 1 dp, 3 dp apart). */
    static Drawable giltRuled(Context c, int fill) {
        Drawable base = new ColorDrawable(fill);
        Drawable thick = new ColorDrawable(GILT);
        Drawable thin = new ColorDrawable(GILT);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{base, thick, thin});
        int h3 = dp(c, 3), h1 = dp(c, 1);
        ld.setLayerInset(1, 0, 0, 0, 0);
        ld.setLayerGravity(1, Gravity.BOTTOM | Gravity.FILL_HORIZONTAL);
        ld.setLayerHeight(1, h3);
        ld.setLayerGravity(2, Gravity.BOTTOM | Gravity.FILL_HORIZONTAL);
        ld.setLayerHeight(2, h1);
        ld.setLayerInsetBottom(2, h3 + dp(c, 3));
        return ld;
    }

    /** Thin gilt reading-progress line. */
    static View progress(Context c, float fraction) {
        return new View(c) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            { setMinimumHeight(dp(c, 6)); setContentDescription(Math.round(fraction * 100) + "% read"); }
            @Override protected void onDraw(Canvas cv) {
                float r = getHeight() / 2f;
                p.setColor(RULE);
                cv.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), r, r, p);
                p.setColor(GILT);
                float w = Math.max(getHeight(), getWidth() * Math.max(0f, Math.min(1f, fraction)));
                if (fraction > 0) cv.drawRoundRect(new RectF(0, 0, w, getHeight()), r, r, p);
            }
        };
    }

    /** C9 / C6: a bilingual snackbar-style bar with an optional action, auto-hiding. */
    static void snackbar(Activity a, FrameLayout host, String message, String action, Runnable onAction, int ms) {
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(rounded(BINDING_DARK, 0, 16, a));
        bar.setElevation(dp(a, 6));
        int p = dp(a, 16);
        bar.setPadding(p, p, p, p);
        TextView t = text(a, "", 17, VELLUM, false);
        t.setText(bi(message));
        bar.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        if (action != null) {
            TextView act = text(a, "", 19, GILT_LIGHT, true);
            act.setText(bi(action));
            act.setPadding(dp(a, 16), dp(a, 8), dp(a, 8), dp(a, 8));
            act.setOnClickListener(v -> { host.removeView(bar); onAction.run(); });
            bar.addView(act);
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.setMargins(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 24));
        host.addView(bar, lp);
        bar.postDelayed(() -> host.removeView(bar), ms);
    }

    static void applySettings(Context c) {
        Settings st = new Settings(c);
        scale = st.largeText() ? 1.2f : 1f;
        String l = st.appLanguage();
        lang = "ur".equals(l) ? 1 : "both".equals(l) ? 2 : 0;
        if (c instanceof Activity) {
            ((Activity) c).getWindow().getDecorView().setLayoutDirection(lang == 1 ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        }
    }

    static void toast(Context c, String msg) { android.widget.Toast.makeText(c, pick(msg), android.widget.Toast.LENGTH_LONG).show(); }
}
