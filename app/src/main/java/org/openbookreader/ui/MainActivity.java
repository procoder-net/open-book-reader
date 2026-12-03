// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.openbookreader.core.Book;
import org.openbookreader.core.Library;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Home: continue reading, my books, find books online, add PDFs, bookmarks. */
public class MainActivity extends Activity {
    private static final int REQ_FOLDER = 1, REQ_FILES = 2;
    private Services svc;
    private Library lib;
    private FrameLayout host;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ScrollView scroller;
    /** Refresh only while a download is in progress, keeping the scroll position (stress-test finding). */
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            boolean active = false;
            for (Book b : lib.books()) if ("downloading".equals(b.downloadState) || "waitingForWifi".equals(b.downloadState)) active = true;
            if (active) build();
            ui.postDelayed(this, active ? 3000 : 10000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        svc = Services.get(this);
        lib = svc.library;
        getWindow().setStatusBarColor(UI.BINDING);
    }

    @Override protected void onResume() { super.onResume(); build(); ui.postDelayed(poll, 3000); }
    @Override protected void onPause() { super.onPause(); ui.removeCallbacks(poll); }

    private void build() {
        int keepY = scroller != null ? scroller.getScrollY() : 0;
        UI.applySettings(this);
        host = new FrameLayout(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UI.VELLUM);
        LinearLayout header = UI.header(this, "کتب خانہ\nMy library", false);
        TextView gear = UI.text(this, "⚙", 30, UI.GILT_LIGHT, false);
        gear.setContentDescription("Settings");
        gear.setPadding(UI.dp(this, 16), 0, UI.dp(this, 6), 0);
        gear.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        header.addView(gear);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        scroller = sv;
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = UI.dp(this, 14);
        list.setPadding(pad, pad, pad, pad * 3);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        List<Book> books = lib.booksByRecent();
        if (books.isEmpty()) welcome(list);
        else {
            String lastId = lib.lastBookId();
            Book last = lastId == null ? null : lib.get(lastId);
            if (last != null && last.openFailures < 2) list.addView(hero(last), UI.full(this, 4));

            LinearLayout tiles = new LinearLayout(this);
            tiles.setBaselineAligned(false);
            Button find = UI.button(this, "🔍  کتابیں تلاش کریں\nFind books", UI.BINDING, Color.WHITE);
            find.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
            Button marks = UI.button(this, "★  بک مارک\nBookmarks", UI.GILT, UI.INK);
            marks.setOnClickListener(v -> startActivity(new Intent(this, BookmarksActivity.class)));
            tiles.addView(find, UI.weight(this, 1, 4));
            tiles.addView(marks, UI.weight(this, 1, 4));
            list.addView(tiles);

            list.addView(section("میری کتابیں\nMy books"));
            for (Book bk : books) list.addView(bookRow(bk), UI.full(this, 5));

            Button add = UI.button(this, "＋  اپنی PDF شامل کریں\nAdd my PDFs", UI.VELLUM, UI.BINDING);
            add.setOnClickListener(v -> askAdd());
            list.addView(add, UI.full(this, 6));
        }
        host.addView(root, new FrameLayout.LayoutParams(-1, -1));
        setContentView(host);
        if (keepY > 0) sv.post(() -> sv.scrollTo(0, keepY));
    }

    private ImageView cover(Book b, int wDp, int hDp) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(UI.rounded(UI.RULE, 0, 6, this));
        iv.setClipToOutline(true);
        iv.setElevation(UI.dp(this, 3));
        iv.setLayoutParams(new LinearLayout.LayoutParams(UI.dp(this, wDp), UI.dp(this, hDp)));
        Covers.load(this, b, iv);
        return iv;
    }

    /** Continue reading: the one large element on the home screen. */
    private View hero(Book last) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int p = UI.dp(this, 18);
        card.setPadding(p, p, p, p);
        card.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF),
                UI.rounded(UI.BINDING, 0, 22, this), null));
        card.setElevation(UI.dp(this, 4));
        card.addView(cover(last, 92, 128));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(UI.dp(this, 16), 0, 0, 0);
        TextView k = UI.text(this, "", 16, UI.GILT_LIGHT, true);
        k.setText(UI.bi("پڑھنا جاری رکھیں\nContinue reading"));
        k.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
        k.setGravity(UI.titleGravity());
        t.addView(k);
        TextView title = UI.titleText(this, "\u2068" + last.title + "\u2069", 21, UI.VELLUM);
        title.setMaxLines(3);
        title.setPadding(0, UI.dp(this, 8), 0, UI.dp(this, 8));
        t.addView(title);
        int lp = lib.lastPage(last.id);
        t.addView(UI.text(this, UI.pageOf(lp + 1, last.pages), 17, Color.WHITE, true));
        if (last.pages > 0) {
            View pr = UI.progress(this, (lp + 1f) / last.pages);
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, UI.dp(this, 6));
            pl.topMargin = UI.dp(this, 8);
            t.addView(pr, pl);
        }
        card.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        card.setOnClickListener(v -> open(last));
        card.setContentDescription("Continue reading " + last.title + ", page " + (lp + 1));
        return card;
    }

    private void welcome(LinearLayout list) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(this, 22);
        card.setPadding(p, p, p, p);
        card.setBackground(UI.rounded(UI.SURFACE, 0, 22, this));
        card.setElevation(UI.dp(this, 2));
        card.addView(UI.titleText(this, UI.inline("السلام علیکم", "Welcome"), 32, UI.BINDING));
        TextView t = UI.text(this, "", 19, UI.INK, false);
        t.setText(UI.bi("پرانی اور نایاب کتابیں بڑے حروف میں پڑھیں\nRead old and rare books in large print"));
        t.setPadding(0, UI.dp(this, 10), 0, UI.dp(this, 18));
        card.addView(t);
        Button find = UI.button(this, "🔍  آن لائن کتابیں تلاش کریں\nFind books online", UI.BINDING, Color.WHITE);
        find.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        card.addView(find, UI.full(this, 4));
        Button add = UI.button(this, "＋  اپنی PDF شامل کریں\nAdd my PDFs", UI.VELLUM, UI.BINDING);
        add.setOnClickListener(v -> askAdd());
        card.addView(add, UI.full(this, 4));
        list.addView(card, UI.full(this, 4));
    }

    private View bookRow(Book bk) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int p = UI.dp(this, 14);
        card.setPadding(p, p, UI.dp(this, 4), p);
        UI.ripple(card, UI.SURFACE, 0);
        card.addView(cover(bk, 58, 80));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(UI.dp(this, 14), 0, UI.dp(this, 4), 0);
        TextView title = UI.titleText(this, "\u2068" + bk.title + "\u2069", 18, UI.INK);
        title.setMaxLines(2);
        t.addView(title);
        String where = bk.blocked != null ? "⛔ " + UI.inline("دستیاب نہیں", "Unavailable")
                : bk.isDownloaded() ? "✓ " + UI.inline("فون پر محفوظ", "Saved offline")
                : bk.isIa() ? "🌐 " + UI.inline("آن لائن", "Online · Internet Archive") : "📱 " + UI.inline("اس فون پر", "On this phone");
        where += "   " + (bk.rtl ? UI.inline("دائیں سے بائیں ←", "Right-to-left ←") : UI.inline("بائیں سے دائیں →", "Left-to-right →"));
        TextView w = UI.text(this, where, 14, UI.MUTED, false);
        w.setPadding(0, UI.dp(this, 4), 0, 0);
        t.addView(w);
        String status = Downloads.refresh(this, lib, bk);
        if (status != null) { TextView st = UI.text(this, "", 15, UI.MADDER, true); st.setText(UI.bi(status)); t.addView(st); }
        int lp = lib.lastPage(bk.id);
        if (bk.pages > 0) {
            View pr = UI.progress(this, lp > 0 ? (lp + 1f) / bk.pages : 0f);
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, UI.dp(this, 5));
            pl.topMargin = UI.dp(this, 8);
            t.addView(pr, pl);
        }
        TextView pg = UI.text(this, lp > 0 ? UI.pageOf(lp + 1, bk.pages) : (bk.pages > 0 ? UI.inline(bk.pages + " صفحات", bk.pages + " pages") : ""), 14, UI.BINDING, true);
        pg.setPadding(0, UI.dp(this, 4), 0, 0);
        t.addView(pg);
        card.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        TextView dots = UI.text(this, "⋮", 30, UI.MUTED, true);
        dots.setPadding(UI.dp(this, 14), UI.dp(this, 8), UI.dp(this, 14), UI.dp(this, 8));
        dots.setContentDescription("Options for " + bk.title);
        dots.setOnClickListener(v -> bookMenu(bk));
        card.addView(dots);
        card.setOnClickListener(v -> open(bk));
        return card;
    }

    private void bookMenu(Book bk) {
        List<Sheet.Item> items = new ArrayList<>();
        items.add(new Sheet.Item("📖", "پڑھیں\nRead", () -> open(bk)));
        items.add(new Sheet.Item("⇄", bk.rtl ? "سمت: دائیں سے بائیں — بدلیں\nDirection: right-to-left — change" : "سمت: بائیں سے دائیں — بدلیں\nDirection: left-to-right — change",
                () -> { bk.rtl = !bk.rtl; lib.update(bk); build(); }));
        if (bk.isIa() && !"downloading".equals(bk.downloadState) && !"waitingForWifi".equals(bk.downloadState) && !bk.isDownloaded())
            items.add(new Sheet.Item("⬇", "آف لائن کے لیے محفوظ کریں\nSave for offline", () -> SearchActivity.startDownloadFor(this, bk, this::build)));
        if (bk.isIa() && ("downloading".equals(bk.downloadState) || "waitingForWifi".equals(bk.downloadState)))
            items.add(new Sheet.Item("✕", "ڈاؤن لوڈ روکیں\nCancel download", () -> { Downloads.cancelOrDelete(this, lib, bk); build(); }));
        if (bk.isDownloaded())
            items.add(new Sheet.Item("🗑", "محفوظ کاپی ہٹائیں\nDelete offline copy", () -> { Downloads.cancelOrDelete(this, lib, bk); build(); }));
        items.add(Sheet.Item.danger("✕", "میری کتابوں سے ہٹائیں\nRemove from my books", () -> confirmRemove(bk)));
        Sheet.menu(this, "\u2068" + bk.title + "\u2069", null, items.toArray(new Sheet.Item[0]));
    }

    private void confirmRemove(Book bk) {
        Sheet.confirm(this, "ہٹائیں؟\nRemove this book?", "\u2068" + bk.title + "\u2069\n" + Msg.two("آپ کی اپنی PDF فائل حذف نہیں ہوگی", "Your own PDF file is not deleted"),
                "ہٹائیں\nRemove", true, () -> {
                    if (bk.isIa()) Downloads.cancelOrDelete(this, lib, bk);
                    Library.Removed r = lib.remove(bk.id);
                    build();
                    UI.snackbar(this, host, Msg.two("ہٹا دی گئی", "Removed"), "واپس\nUndo", () -> { lib.undoRemove(r); build(); }, 10000);
                });
    }

    private void open(Book bk) {
        startActivity(new Intent(this, ReaderActivity.class).putExtra(ReaderActivity.EXTRA_BOOK, bk.id));
    }

    private LinearLayout card(int fill, int stroke) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(this, 16);
        c.setPadding(p, p, p, p);
        UI.ripple(c, fill, stroke);
        return c;
    }

    private TextView section(String s) {
        TextView t = UI.text(this, "", 18, UI.MUTED, true);
        t.setText(UI.bi(s));
        t.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
        t.setGravity(UI.titleGravity());
        t.setPadding(UI.dp(this, 6), UI.dp(this, 18), 0, UI.dp(this, 4));
        return t;
    }

    // ---------------- adding local PDFs (F1.4)
    private void askAdd() {
        Sheet.menu(this, "PDF شامل کریں\nAdd PDFs", null,
                new Sheet.Item("📁", "پورا فولڈر\nA whole folder", () -> {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    try { startActivityForResult(i, REQ_FOLDER); } catch (Exception e) { pickFiles(); }
                }),
                new Sheet.Item("📄", "فائلیں منتخب کریں\nPick files", this::pickFiles));
    }

    private void pickFiles() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/pdf");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, REQ_FILES);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        int added = 0;
        if (req == REQ_FOLDER && data.getData() != null) {
            Uri tree = data.getData();
            try { getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) { }
            List<String[]> found = new ArrayList<>();
            scan(tree, DocumentsContract.getTreeDocumentId(tree), found, 0);
            found.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));
            for (String[] f : found) { Book nb = Book.pdf(f[0], f[1]); nb.rtl = new Settings(this).defaultRtl(); lib.add(nb); added++; }
        } else if (req == REQ_FILES) {
            List<Uri> uris = new ArrayList<>();
            if (data.getClipData() != null) for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
            else if (data.getData() != null) uris.add(data.getData());
            for (Uri u : uris) {
                try { getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) { }
                Book nb = Book.pdf(u.toString(), displayName(u)); nb.rtl = new Settings(this).defaultRtl(); lib.add(nb);
                added++;
            }
        }
        UI.toast(this, added == 0 ? Msg.two("کوئی PDF نہیں ملی", "No PDF files found there") : Msg.two(added + " کتابیں شامل", added + " books added"));
        build();
    }

    private void scan(Uri tree, String docId, List<String[]> out, int depth) {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
        String[] cols = {DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (Cursor c = getContentResolver().query(children, cols, null, null, null)) {
            if (c == null) return;
            while (c.moveToNext()) {
                String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) { if (depth < 2) scan(tree, id, out, depth + 1); }
                else if (name != null && name.toLowerCase(Locale.ROOT).endsWith(".pdf"))
                    out.add(new String[]{DocumentsContract.buildDocumentUriUsingTree(tree, id).toString(), name});
            }
        } catch (Exception ignored) { }
    }

    private String displayName(Uri u) {
        try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) { }
        String s = u.getLastPathSegment();
        return s == null ? "Book" : s;
    }
}
