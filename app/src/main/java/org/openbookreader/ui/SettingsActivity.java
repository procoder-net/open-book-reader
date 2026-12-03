// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** A short settings page: few, large rows, each with a plain explanation. */
public class SettingsActivity extends Activity {
    private Settings st;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        st = new Settings(this);
        UI.applySettings(this);
        getWindow().setStatusBarColor(UI.BINDING);
        build();
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UI.VELLUM);
        root.addView(UI.header(this, "ترتیبات\nSettings", true));
        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(this, 12);
        l.setPadding(p, p, p, p * 3);
        sv.addView(l);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        String lg = st.appLanguage();
        l.addView(choice("ایپ کی زبان\nApp language",
                "ur".equals(lg) ? "اردو\nUrdu (right-to-left)" : "both".equals(lg) ? "اردو اور انگریزی\nUrdu and English" : "انگریزی\nEnglish",
                "مینو، بٹن اور پیغامات\nMenus, buttons and messages",
                v -> Sheet.menu(this, "ایپ کی زبان\nApp language", null,
                        Sheet.Item.checked("A", "انگریزی\nEnglish", "en".equals(lg), () -> setLang("en")),
                        Sheet.Item.checked("ا", "اردو\nاردو — Urdu", "ur".equals(lg), () -> setLang("ur")),
                        Sheet.Item.checked("⇄", "دونوں\nUrdu and English together", "both".equals(lg), () -> setLang("both")))));
        l.addView(choice("کتابوں کی سمت\nBook reading direction",
                st.defaultRtl() ? "دائیں سے بائیں (اردو، عربی)\nRight-to-left (Urdu, Arabic)" : "بائیں سے دائیں (انگریزی)\nLeft-to-right (English)",
                "نئی کتابوں کے لیے۔ ہر کتاب میں الگ بدل سکتے ہیں\nFor new books when the language is unknown. Each book can be changed.",
                v -> { st.setDefaultRtl(!st.defaultRtl()); build(); }));
        l.addView(toggle("بڑے حروف اور بٹن\nLarger text and buttons", "پوری ایپ میں\nEverywhere in the app",
                st.largeText(), on -> { st.setLargeText(on); UI.applySettings(this); build(); }));
        l.addView(toggle("رات کے رنگ\nNight colours", "صفحہ گہرا، حروف ہلکے\nDark page, light letters",
                st.night(), st::setNight));
        l.addView(toggle("آواز کے بٹن سے صفحہ\nVolume keys turn pages", "نیچے = اگلا، اوپر = پچھلا\nDown = next, up = previous",
                st.volumeKeys(), st::setVolumeKeys));
        l.addView(toggle("ڈاؤن لوڈ صرف وائی فائی پر\nDownload on Wi-Fi only", "موبائل ڈیٹا بچائیں\nSaves mobile data",
                st.wifiOnly(), st::setWifiOnly));
        Services svc = Services.get(this);
        long mb = svc.pageCache.size() >> 20;
        l.addView(choice("محفوظ صفحات\nSaved pages", mb + " MB",
                "آن لائن کتابوں کے پڑھے ہوئے صفحات۔ صاف کرنے کے لیے ٹیپ کریں\nPages you read online, kept for offline. Tap to clear.",
                v -> Sheet.confirm(this, "محفوظ صفحات صاف کریں؟\nClear saved pages?", Msg.two("آن لائن کتابیں دوبارہ ڈاؤن لوڈ ہوں گی", "Online books will download pages again"),
                        "صاف کریں\nClear", true, () -> { svc.pageCache.setMaxBytes(0); svc.pageCache.setMaxBytes(300L << 20); build(); })));
        l.addView(choice("رازداری اور معلومات\nPrivacy and about", "", "کوئی اکاؤنٹ یا ٹریکنگ نہیں\nNo account, no tracking",
                v -> startActivity(new Intent(this, AboutActivity.class))));
        setContentView(root);
    }

    private void setLang(String v) { st.setAppLanguage(v); UI.applySettings(this); build(); }

    interface OnToggle { void set(boolean on); }

    private View row(String title, String detail, String value) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(this, 18);
        r.setPadding(p, p, p, p);
        UI.ripple(r, UI.SURFACE, 0);
        TextView t = UI.text(this, "", 20, UI.INK, true);
        t.setText(UI.bi(title));
        r.addView(t);
        if (!value.isEmpty()) {
            TextView v = UI.text(this, "", 18, UI.BINDING, true);
            v.setText(UI.bi(value));
            v.setPadding(0, UI.dp(this, 6), 0, 0);
            r.addView(v);
        }
        TextView d = UI.text(this, "", 15, UI.MUTED, false);
        d.setText(UI.bi(detail));
        d.setPadding(0, UI.dp(this, 6), 0, 0);
        r.addView(d);
        r.setLayoutParams(UI.full(this, 6));
        return r;
    }

    private View choice(String title, String value, String detail, View.OnClickListener l) {
        View r = row(title, detail, value);
        r.setOnClickListener(l);
        return r;
    }

    private View toggle(String title, String detail, boolean on, OnToggle cb) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int p = UI.dp(this, 18);
        r.setPadding(p, p, p, p);
        UI.ripple(r, UI.SURFACE, 0);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = UI.text(this, "", 20, UI.INK, true);
        t.setText(UI.bi(title));
        TextView d = UI.text(this, "", 15, UI.MUTED, false);
        d.setText(UI.bi(detail));
        d.setPadding(0, UI.dp(this, 6), 0, 0);
        texts.addView(t);
        texts.addView(d);
        r.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        Switch sw = new Switch(this);
        sw.setChecked(on);
        sw.setScaleX(1.4f);
        sw.setScaleY(1.4f);
        sw.setThumbTintList(android.content.res.ColorStateList.valueOf(on ? UI.BINDING : Color.parseColor("#BDBDBD")));
        sw.setContentDescription(title.replace('\n', ' '));
        sw.setOnCheckedChangeListener((b, v) -> { cb.set(v); sw.setThumbTintList(android.content.res.ColorStateList.valueOf(v ? UI.BINDING : Color.parseColor("#BDBDBD"))); });
        r.addView(sw);
        r.setOnClickListener(v -> sw.toggle());
        r.setLayoutParams(UI.full(this, 6));
        return r;
    }
}
