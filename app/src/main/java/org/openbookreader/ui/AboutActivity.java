// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** X2 privacy note, X7 not-affiliated notice and licence, network status for support. */
public class AboutActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Services svc = Services.get(this);
        UI.applySettings(this);
        getWindow().setStatusBarColor(UI.BINDING);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UI.CREAM);
        root.addView(UI.header(this, "معلومات\nAbout", true));
        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(this, 18);
        l.setPadding(p, p, p, p);
        sv.addView(l);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        add(l, "Open Book Reader " + svc.version, 24, true);
        add(l, UI.para("یہ ایک آزاد ایپ ہے، انٹرنیٹ آرکائیو سے وابستہ نہیں۔",
                "Free and open-source (Apache-2.0). Independent app, not affiliated with or endorsed by the Internet Archive."), 17, false);
        add(l, "رازداری · Privacy", 21, true);
        add(l, UI.para("کوئی اکاؤنٹ، اشتہار یا ٹریکنگ نہیں۔ تلاش اور صفحات صرف archive.org سے آتے ہیں۔",
                "No account, no ads, no tracking. Your library and bookmarks stay on this phone and are not backed up.\n"
                + "Search words and page requests go only to archive.org. Nothing else leaves the phone."), 17, false);
        add(l, "کتابوں کے حقوق · Book rights", 21, true);
        add(l, "Books come from the Internet Archive. Items the Archive restricts or removes are not shown. "
                + "To report a book, use the Report link on its archive.org page.", 17, false);
        add(l, "اشارے · Tips", 21, true);
        add(l, "• Tap the page or ☰ Menu to show buttons\n• Pinch or double-tap to zoom; + and − also work\n"
                + "• Swipe to turn pages; volume keys turn pages too\n• ⋯ More → Normal view fixes zoom and colours", 17, false);
        add(l, "حالت · Status", 21, true);
        add(l, "Saved pages: " + (svc.pageCache.size() >> 20) + " MB\nLast problem: " + (svc.lastError.isEmpty() ? "none" : svc.lastError), 15, false);
        Button src = UI.button(this, "سورس کوڈ · Source code", android.graphics.Color.WHITE, UI.GREEN);
        src.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/procoder-net/open-book-reader"))); } catch (Exception ignored) { } });
        l.addView(src, UI.full(this, 8));
        setContentView(root);
    }

    private void add(LinearLayout l, String s, float sp, boolean bold) {
        TextView t = UI.text(this, UI.pick(s), sp, bold ? UI.GREEN : UI.INK, bold);
        t.setPadding(0, UI.dp(this, bold ? 18 : 6), 0, 0);
        t.setLineSpacing(0, 1.2f);
        l.addView(t);
    }
}
