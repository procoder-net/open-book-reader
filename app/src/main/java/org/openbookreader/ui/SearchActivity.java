// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.openbookreader.core.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** F6: search Internet Archive (big box, language chips, featured shelves, zero-hit fallback). */
public class SearchActivity extends Activity {
    private static final String[][] LANGS = {{"all", "سب · All"}, {"urd", "اردو · Urdu"}, {"ara", "عربی · Arabic"},
            {"eng", "انگریزی · English"}, {"hin", "ہندی · Hindi"}, {"per", "فارسی · Persian"}};
    private Services svc;
    private EditText box;
    private LinearLayout results, chips;
    private TextView status;
    private Button more;
    private String lang = "urd", lastQuery = "";
    private int page = 1, found = 0;
    private volatile int token = 0;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> covers = new LruCache<>(40);
    private int coverLoads = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        svc = Services.get(this);
        UI.applySettings(this);
        getWindow().setStatusBarColor(UI.GREEN);
        lang = getSharedPreferences("ui", MODE_PRIVATE).getString("searchLang", "urd");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UI.CREAM);
        root.addView(UI.header(this, "کتابیں تلاش کریں\nFind books", true));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(UI.dp(this, 10), UI.dp(this, 10), UI.dp(this, 10), 0);
        box = new EditText(this);
        box.setHint(UI.inline("کتاب کا نام", "Book title or author"));
        box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        box.setSingleLine(true);
        box.setInputType(InputType.TYPE_CLASS_TEXT);
        box.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        box.setOnEditorActionListener((v, a, e) -> { search(true); return true; });
        bar.addView(box, new LinearLayout.LayoutParams(0, -2, 1));
        Button go = UI.button(this, "🔍 تلاش\nSearch", UI.GREEN, Color.WHITE);
        go.setOnClickListener(v -> search(true));
        bar.addView(go, new LinearLayout.LayoutParams(-2, -2));
        root.addView(bar);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        chips = new LinearLayout(this);
        chips.setPadding(UI.dp(this, 6), UI.dp(this, 6), UI.dp(this, 6), UI.dp(this, 2));
        hs.addView(chips);
        root.addView(hs);
        drawChips();

        status = UI.text(this, "", 17, UI.GREY, false);
        status.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
        status.setGravity(UI.titleGravity());
        status.setPadding(UI.dp(this, 14), UI.dp(this, 6), UI.dp(this, 14), 0);
        root.addView(status);

        ScrollView sv = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setPadding(UI.dp(this, 10), UI.dp(this, 6), UI.dp(this, 10), UI.dp(this, 40));
        sv.addView(results);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        showShelves();
    }

    private void drawChips() {
        chips.removeAllViews();
        for (String[] l : LANGS) {
            boolean on = l[0].equals(lang);
            String chipLabel = !l[1].contains(" · ") ? l[1] : UI.lang == 0 ? l[1].substring(l[1].indexOf(" · ") + 3) : UI.lang == 1 ? l[1].substring(0, l[1].indexOf(" · ")) : l[1].replace(" · ", "  ");
            TextView c = UI.text(this, chipLabel, 17, on ? Color.WHITE : UI.BINDING, true);
            c.setPadding(UI.dp(this, 16), UI.dp(this, 10), UI.dp(this, 16), UI.dp(this, 10));
            c.setBackground(UI.rounded(on ? UI.BINDING : UI.SURFACE, on ? 0 : UI.RULE, 24, this));
            c.setContentDescription(UI.pick(l[1]) + (on ? ", selected" : ""));
            c.setOnClickListener(v -> {
                lang = l[0];
                getSharedPreferences("ui", MODE_PRIVATE).edit().putString("searchLang", lang).apply();
                drawChips();
                if (!lastQuery.isEmpty()) search(true);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(UI.dp(this, 4), 0, UI.dp(this, 4), 0);
            chips.addView(c, lp);
        }
    }

    /** F6.8: featured shelves = zero typing. */
    private void showShelves() {
        results.removeAllViews();
        status.setText(UI.bi(Msg.two("یا ان میں سے کوئی شیلف کھولیں", "Or open one of these shelves")));
        try {
            byte[] raw;
            try (java.io.InputStream in = getAssets().open("shelves.json")) { raw = in.readAllBytes(); }
            for (Shelves.Shelf s : Shelves.parse(new String(raw, StandardCharsets.UTF_8))) {
                Button b = UI.button(this, "📚  " + s.title, UI.VELLUM, UI.BINDING);
                b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                b.setOnClickListener(v -> { lang = s.lang; drawChips(); runSearch(s.query, s.lang, 1, true, false); });
                results.addView(b, UI.full(this, 5));
            }
        } catch (Exception ignored) { }
    }

    private void search(boolean fresh) {
        String q = box.getText().toString().trim();
        if (q.length() < 2) { UI.toast(this, Msg.two("کم از کم دو حروف لکھیں", "Type at least 2 letters")); return; }
        runSearch(q, lang, fresh ? 1 : page + 1, fresh, false);
    }

    private void runSearch(String q, String l, int pg, boolean fresh, boolean widened) {
        lastQuery = q;
        page = pg;
        final int t = ++token;
        if (fresh) { results.removeAllViews(); coverLoads = 0; }
        if (more != null) results.removeView(more);
        status.setText(UI.bi(Msg.two("تلاش جاری ہے…", "Searching…")));
        svc.net.execute(() -> {
            try {
                Ia.SearchResult r = Ia.parseSearch(IaClient.getJson(svc, Ia.searchUrl(q, l, pg)));
                ui.post(() -> {
                    if (t != token) return;
                    if (r.numFound == 0 && !"all".equals(l) && !widened && pg == 1) { // F6.9
                        lang = "all"; drawChips();
                        runSearch(q, "all", 1, true, true);
                        return;
                    }
                    found = r.numFound;
                    if (r.numFound == 0) { status.setText(UI.bi(Msg.NO_RESULTS)); return; }
                    status.setText((widened ? UI.pick(Msg.WIDENED) + "\n" : "") + UI.inline(r.numFound + " کتابیں ملیں", r.numFound + " books found"));
                    for (Ia.Hit h : r.hits) results.addView(hitCard(h), UI.full(this, 5));
                    if (page * Ia.ROWS < found) {
                        more = UI.button(this, "مزید نتائج · More results", Color.WHITE, UI.GREEN);
                        more.setOnClickListener(v -> runSearch(q, l, page + 1, false, widened));
                        results.addView(more, UI.full(this, 6));
                    }
                });
            } catch (Exception e) {
                svc.lastError = String.valueOf(e.getMessage());
                ui.post(() -> { if (t == token) status.setText(UI.bi(Msg.NET_ERROR)); });
            }
        });
    }

    private View hitCard(Ia.Hit h) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int p = UI.dp(this, 12);
        card.setPadding(p, p, p, p);
        UI.ripple(card, UI.SURFACE, 0);
        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
        cover.setBackground(UI.rounded(UI.RULE, 0, 6, this));
        cover.setClipToOutline(true);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(cover, new LinearLayout.LayoutParams(UI.dp(this, 64), UI.dp(this, 88)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(UI.dp(this, 12), 0, 0, 0);
        TextView title = UI.text(this, "⁨" + h.title + "⁩", 19, UI.INK, true);
        title.setMaxLines(3);
        texts.addView(title);
        String meta = (h.creator.isEmpty() ? "" : h.creator + "\n") + (h.year.isEmpty() ? "" : h.year + "   ") + h.language;
        TextView m = UI.text(this, meta, 15, UI.GREY, false);
        m.setMaxLines(2);
        texts.addView(m);
        card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        card.setOnClickListener(v -> bookSheet(this, h.id, h.title, h.creator, h.language, null));
        loadCover(h.id, cover);
        return card;
    }

    /** Covers: tiny (n0_w200), through the shared limiter, at most 12 per screen of results (C2-4). */
    private void loadCover(String id, ImageView iv) {
        Bitmap c = covers.get(id);
        if (c != null) { iv.setImageBitmap(c); return; }
        if (coverLoads >= 12 * page) return;
        coverLoads++;
        svc.net.execute(() -> {
            try {
                Bitmap b = IaPageSource.decode(svc.fetcher.fetch(id, 0, 200, 1), 200);
                ui.post(() -> { covers.put(id, b); iv.setImageBitmap(b); });
            } catch (Exception ignored) { }
        });
    }

    /** The book sheet (F6.3): checks rights (L1) and what can be read, then Read now / Save offline / View on archive.org. */
    static void bookSheet(Activity a, String id, String title, String creator, String language, Runnable after) {
        Services svc = Services.get(a);
        android.app.Dialog wait = Sheet.waiting(a, "\u2068" + title + "\u2069", Msg.two("معلومات حاصل کی جا رہی ہیں…", "Getting details…"));
        Handler ui = new Handler(Looper.getMainLooper());
        svc.net.execute(() -> {
            try {
                Ia.Item it = Ia.parseMetadata(id, IaClient.getJson(svc, Ia.metadataUrl(id)));
                ui.post(() -> { wait.dismiss(); showSheet(a, it, after); });
            } catch (Exception e) {
                ui.post(() -> { wait.dismiss(); UI.toast(a, Msg.NET_ERROR); });
            }
        });
    }

    private static void showSheet(Activity a, Ia.Item it, Runnable after) {
        Services svc = Services.get(a);
        Library lib = svc.library;
        if (it.blockedReason != null) { UI.toast(a, Msg.BLOCKED); return; }
        boolean rtl = Direction.defaultRtl(it.language, it.pageProgression, new Settings(a).defaultRtl());
        StringBuilder info = new StringBuilder();
        if (!it.creator.isEmpty()) info.append(it.creator).append('\n');
        info.append(rtl ? UI.inline("دائیں سے بائیں", "Reads right-to-left") : UI.inline("بائیں سے دائیں", "Reads left-to-right"));
        if (!it.language.isEmpty()) info.append("   ").append(it.language);
        if (it.pdfSize > 0) info.append("\nPDF ").append(it.pdfSize >> 20).append(" MB");
        if (!it.hasPageImages && it.pdfName == null) info.append("\n").append(UI.pick(Msg.CANT_READ));
        java.util.List<Sheet.Item> items = new java.util.ArrayList<>();
        if (it.hasPageImages) items.add(new Sheet.Item("📖", "ابھی پڑھیں\nRead now", () -> {
            Book bk = lib.add(Book.ia(it.id, it.title, it.creator, it.language, rtl));
            a.startActivity(new Intent(a, ReaderActivity.class).putExtra(ReaderActivity.EXTRA_BOOK, bk.id));
            if (after != null) after.run();
        }));
        if (it.pdfName != null) items.add(new Sheet.Item("⬇", "آف لائن کے لیے محفوظ کریں\nSave for offline", () -> {
            Book bk = lib.add(Book.ia(it.id, it.title, it.creator, it.language, rtl));
            confirmDownload(a, bk, it, after);
        }));
        items.add(new Sheet.Item("＋", "میری کتابوں میں رکھیں\nAdd to my books", () -> {
            lib.add(Book.ia(it.id, it.title, it.creator, it.language, rtl));
            UI.toast(a, Msg.two("شامل کر دی گئی", "Added to my books"));
        }));
        items.add(new Sheet.Item("🌐", "archive.org پر دیکھیں\nView on archive.org", () -> {
            try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Ia.BASE + "/details/" + it.id))); } catch (Exception ignored) { }
        }));
        Sheet.menu(a, "\u2068" + it.title + "\u2069", info.toString(), items.toArray(new Sheet.Item[0]));
    }

    private static void confirmDownload(Activity a, Book bk, Ia.Item it, Runnable after) {
        long free = Services.booksDir(a).getUsableSpace();
        String size = it.pdfSize > 0 ? (it.pdfSize >> 20) + " MB — " + Math.max(1, it.pdfSize * 100 / Math.max(1, free)) + "% of free space" : null;
        boolean wifi = new Settings(a).wifiOnly();
        Sheet.menu(a, "آف لائن کے لیے محفوظ کریں\nSave for offline", size,
                Sheet.Item.checked("📶", "صرف وائی فائی پر\nOn Wi-Fi only", wifi, () -> doDownload(a, bk, it, true, after)),
                Sheet.Item.checked("📱", "کسی بھی نیٹ ورک پر\nOn any network (uses mobile data)", !wifi, () -> doDownload(a, bk, it, false, after)));
    }

    private static void doDownload(Activity a, Book bk, Ia.Item it, boolean wifi, Runnable after) {
        String err = Downloads.start(a, Services.get(a).library, bk, it.pdfName, it.pdfSize, wifi);
        new Settings(a).setWifiOnly(wifi);
        UI.toast(a, err == null ? Msg.two("ڈاؤن لوڈ شروع", "Download started") : err);
        if (after != null) after.run();
    }

    /** Used from the library's book menu. */
    static void startDownloadFor(Activity a, Book bk, Runnable after) {
        Services svc = Services.get(a);
        Handler ui = new Handler(Looper.getMainLooper());
        svc.net.execute(() -> {
            try {
                Ia.Item it = Ia.parseMetadata(bk.iaId, IaClient.getJson(svc, Ia.metadataUrl(bk.iaId)));
                ui.post(() -> {
                    if (it.blockedReason != null) { UI.toast(a, Msg.BLOCKED); return; }
                    if (it.pdfName == null) { UI.toast(a, Msg.CANT_READ); return; }
                    confirmDownload(a, bk, it, after);
                });
            } catch (Exception e) { ui.post(() -> UI.toast(a, Msg.NET_ERROR)); }
        });
    }
}
