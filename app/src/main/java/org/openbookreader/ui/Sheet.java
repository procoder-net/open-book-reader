// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** One bottom-sheet component for every menu, confirmation and small form in the app (uniform look). */
final class Sheet {
    private Sheet() { }

    static final class Item {
        final String icon, label; final Runnable action; final boolean danger; final boolean checked;
        Item(String icon, String label, Runnable action) { this(icon, label, action, false, false); }
        Item(String icon, String label, Runnable action, boolean danger, boolean checked) {
            this.icon = icon; this.label = label; this.action = action; this.danger = danger; this.checked = checked;
        }
        static Item danger(String icon, String label, Runnable a) { return new Item(icon, label, a, true, false); }
        static Item checked(String icon, String label, boolean on, Runnable a) { return new Item(icon, label, a, false, on); }
    }

    /** Base sheet: rounded top, gilt handle, optional title and subtitle. Returns the dialog and its content column. */
    static Object[] base(Activity a, String title, String subtitle) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(a, 20);
        col.setPadding(p, UI.dp(a, 10), p, UI.dp(a, 24));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(UI.VELLUM);
        float r = UI.dp(a, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        col.setBackground(bg);
        View handle = new View(a);
        handle.setBackground(UI.rounded(UI.GILT, 0, 3, a));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(UI.dp(a, 44), UI.dp(a, 5));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        hl.bottomMargin = UI.dp(a, 14);
        col.addView(handle, hl);
        if (title != null) {
            TextView t = UI.titleText(a, "", 21, UI.INK);
            t.setText(UI.bi(title));
            t.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
            t.setGravity(UI.titleGravity());
            t.setMaxLines(4);
            col.addView(t);
        }
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = UI.text(a, "", 16, UI.MUTED, false);
            s.setText(UI.bi(subtitle));
            s.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
            s.setGravity(UI.titleGravity());
            s.setPadding(0, UI.dp(a, 6), 0, 0);
            col.addView(s);
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(col);
        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setDimAmount(0.45f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.getAttributes().windowAnimations = android.R.style.Animation_InputMethod;
        }
        return new Object[]{d, col};
    }

    /** A menu: large rows, each with an icon disc and a two-line (Urdu / English) label. */
    static Dialog menu(Activity a, String title, String subtitle, Item... items) {
        Object[] b = base(a, title, subtitle);
        Dialog d = (Dialog) b[0];
        LinearLayout col = (LinearLayout) b[1];
        View gap = new View(a);
        col.addView(gap, new LinearLayout.LayoutParams(1, UI.dp(a, 10)));
        for (Item it : items) col.addView(row(a, d, it));
        d.show();
        return d;
    }

    private static View row(Activity a, Dialog d, Item it) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int p = UI.dp(a, 12);
        r.setPadding(p, p, p, p);
        r.setMinimumHeight(UI.dp(a, 68));
        r.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22000000),
                UI.rounded(UI.SURFACE, 0, 16, a), null));
        TextView icon = UI.text(a, it.icon, 22, it.danger ? UI.MADDER : UI.BINDING, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(UI.rounded(it.danger ? 0x1A9E2A2B : 0x1A0F4C45, 0, 22, a));
        r.addView(icon, new LinearLayout.LayoutParams(UI.dp(a, 44), UI.dp(a, 44)));
        TextView t = UI.text(a, "", 18, it.danger ? UI.MADDER : UI.INK, true);
        t.setText(UI.bi(it.label));
        t.setPadding(UI.dp(a, 14), 0, UI.dp(a, 8), 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (it.checked) r.addView(UI.text(a, "✓", 22, UI.GILT, true));
        r.setContentDescription(UI.pick(it.label).replace('\n', ' '));
        r.setOnClickListener(v -> { d.dismiss(); if (it.action != null) it.action.run(); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = UI.dp(a, 8);
        r.setLayoutParams(lp);
        return r;
    }

    /** Confirmation with one clear primary action (red when destructive) and a quiet cancel. */
    static Dialog confirm(Activity a, String title, String message, String yes, boolean danger, Runnable onYes) {
        Object[] b = base(a, title, message);
        Dialog d = (Dialog) b[0];
        LinearLayout col = (LinearLayout) b[1];
        LinearLayout row = new LinearLayout(a);
        row.setBaselineAligned(false);
        row.setPadding(0, UI.dp(a, 18), 0, 0);
        Button cancel = UI.button(a, "منسوخ\nCancel", UI.VELLUM, UI.BINDING);
        cancel.setOnClickListener(v -> d.dismiss());
        Button ok = UI.button(a, yes, danger ? UI.MADDER : UI.BINDING, Color.WHITE);
        ok.setOnClickListener(v -> { d.dismiss(); onYes.run(); });
        row.addView(cancel, UI.weight(a, 1, 4));
        row.addView(ok, UI.weight(a, 1, 4));
        col.addView(row);
        d.show();
        return d;
    }

    interface OnText { void done(String text); }

    /** A one-field form (page number or bookmark name), keyboard shown. */
    static Dialog input(Activity a, String title, String hint, boolean digits, int maxLen, String yes, OnText onDone) {
        Object[] b = base(a, title, null);
        Dialog d = (Dialog) b[0];
        LinearLayout col = (LinearLayout) b[1];
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, (digits ? 34 : 21) * UI.scale);
        e.setGravity(Gravity.CENTER);
        e.setSingleLine(true);
        e.setBackground(UI.rounded(UI.SURFACE, UI.RULE, 16, a));
        e.setPadding(UI.dp(a, 16), UI.dp(a, 14), UI.dp(a, 16), UI.dp(a, 14));
        if (digits) {
            e.setInputType(InputType.TYPE_CLASS_TEXT);
            e.setKeyListener(DigitsKeyListener.getInstance("0123456789٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹"));
        }
        if (maxLen > 0) e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLen)});
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2);
        el.topMargin = UI.dp(a, 16);
        col.addView(e, el);
        LinearLayout row = new LinearLayout(a);
        row.setBaselineAligned(false);
        row.setPadding(0, UI.dp(a, 14), 0, 0);
        Button cancel = UI.button(a, "منسوخ\nCancel", UI.VELLUM, UI.BINDING);
        cancel.setOnClickListener(v -> d.dismiss());
        Button ok = UI.button(a, yes, UI.BINDING, Color.WHITE);
        ok.setOnClickListener(v -> { d.dismiss(); onDone.done(e.getText().toString()); });
        e.setOnEditorActionListener((v, act, ev) -> { d.dismiss(); onDone.done(e.getText().toString()); return true; });
        row.addView(cancel, UI.weight(a, 1, 4));
        row.addView(ok, UI.weight(a, 1, 4));
        col.addView(row);
        Window w = d.getWindow();
        if (w != null) w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        d.show();
        e.requestFocus();
        return d;
    }

    /** "Please wait" sheet with a message; caller dismisses it. */
    static Dialog waiting(Activity a, String title, String message) {
        Object[] b = base(a, title, message);
        Dialog d = (Dialog) b[0];
        android.widget.ProgressBar pb = new android.widget.ProgressBar(a);
        pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(UI.GILT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = UI.dp(a, 16);
        ((LinearLayout) b[1]).addView(pb, lp);
        d.show();
        return d;
    }
}
