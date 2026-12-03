// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.openbookreader.core.Book;
import org.openbookreader.core.Library;

import java.util.Date;

/** F4.3: bookmarks across all books. */
public class BookmarksActivity extends Activity {
    private Library lib;
    private boolean pick;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        lib = Services.get(this).library;
        UI.applySettings(this);
        pick = getIntent().getBooleanExtra("pick", false);
        getWindow().setStatusBarColor(UI.BINDING);
        build();
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UI.CREAM);
        root.addView(UI.header(this, "بک مارک\nBookmarks", true));
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int p = UI.dp(this, 12);
        list.setPadding(p, p, p, p * 3);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        var marks = lib.bookmarks();
        if (marks.isEmpty()) {
            TextView t = UI.text(this, "", 21, UI.GREY, false);
            t.setText(UI.bi(Msg.two("ابھی کوئی بک مارک نہیں", "No bookmarks yet") + "\n\n"
                    + Msg.two("پڑھتے ہوئے ☆ بک مارک دبائیں", "While reading, tap ☆ Bookmark")));
            t.setGravity(Gravity.CENTER);
            t.setPadding(p, p * 4, p, p);
            list.addView(t);
        }
        for (Library.Bookmark m : marks) {
            Book bk = lib.get(m.bookId);
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            int cp = UI.dp(this, 14);
            card.setPadding(cp, cp, cp / 2, cp);
            UI.ripple(card, UI.SURFACE, 0);
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            String title = m.label.isEmpty() ? UI.pageOf(m.page + 1, 0) : m.label;
            texts.addView(UI.text(this, "★ ⁨" + title + "⁩", 22, UI.INK, true));
            texts.addView(UI.text(this, (bk != null ? "⁨" + bk.title + "⁩" : "—") + "  ·  " + UI.pageOf(m.page + 1, 0), 17, UI.GREEN, true));
            texts.addView(UI.text(this, DateFormat.getMediumDateFormat(this).format(new Date(m.time)), 14, UI.GREY, false));
            card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
            Button del = UI.button(this, "ہٹائیں\nDelete", UI.VELLUM, UI.MADDER);
            del.setTextColor(UI.MADDER);
            del.setTextSize(15);
            del.setOnClickListener(v -> Sheet.confirm(this, "بک مارک ہٹائیں؟\nDelete this bookmark?", title,
                    "ہٹائیں\nDelete", true, () -> { lib.removeBookmark(m.bookId, m.page); build(); }));
            card.addView(del, new LinearLayout.LayoutParams(-2, -2));
            card.setOnClickListener(v -> {
                if (bk == null) return;
                if (pick) setResult(RESULT_OK, new Intent().putExtra(ReaderActivity.EXTRA_BOOK, m.bookId).putExtra(ReaderActivity.EXTRA_PAGE, m.page));
                else startActivity(new Intent(this, ReaderActivity.class).putExtra(ReaderActivity.EXTRA_BOOK, m.bookId).putExtra(ReaderActivity.EXTRA_PAGE, m.page));
                finish();
            });
            list.addView(card, UI.full(this, 6));
        }
        setContentView(root);
    }
}
