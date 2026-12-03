// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.openbookreader.core.Book;
import org.openbookreader.core.Ia;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** F3.10: page pictures; order follows the book's direction; viewport-only loading (X5, X9). */
public class ThumbsActivity extends Activity {
    private static final int THUMB_PX = 240;
    private PageSource source;
    private int count, current;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final LruCache<Integer, Bitmap> cache = new LruCache<Integer, Bitmap>(8 << 20) {
        @Override protected int sizeOf(Integer k, Bitmap b) { return b.getByteCount(); }
    };
    private GridView grid;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(UI.BINDING);
        Services svc = Services.get(this);
        UI.applySettings(this);
        Book book = svc.library.get(getIntent().getStringExtra(ReaderActivity.EXTRA_BOOK));
        current = getIntent().getIntExtra(ReaderActivity.EXTRA_PAGE, 0);
        if (book == null) { finish(); return; }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#EEEEEE"));
        root.addView(UI.header(this, "صفحات\nPages", true));
        TextView hint = UI.text(this, "", 17, UI.GREY, false);
        hint.setText(UI.bi(Msg.two("کھولنے کے لیے صفحے پر ٹیپ کریں", "Tap a page to open it")));
        hint.setPadding(UI.dp(this, 14), UI.dp(this, 8), UI.dp(this, 14), 0);
        root.addView(hint);
        grid = new GridView(this);
        float wdp = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density;
        int cols = wdp < 600 ? Math.max(2, Math.min(3, (int) (wdp / 130))) : (int) (wdp / 160); // C12: >=120 dp, <=3 on phones
        grid.setNumColumns(cols);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(UI.dp(this, 10));
        grid.setHorizontalSpacing(UI.dp(this, 10));
        int p = UI.dp(this, 10);
        grid.setPadding(p, p, p, p);
        grid.setClipToPadding(false);
        grid.setFastScrollEnabled(true);
        grid.setLayoutDirection(book.rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        exec.execute(() -> {
            try {
                PageSource s;
                if (book.isDownloaded()) s = new PdfPageSource(this, book.localPath);
                else if (book.isIa()) s = new IaPageSource(svc.fetcher, book.iaId, book.pages);
                else s = new PdfPageSource(this, book.uri);
                ui.post(() -> {
                    if (isDestroyed()) { s.close(); return; }
                    source = s; count = s.count();
                    grid.setAdapter(new Adapter());
                    grid.setSelection(Math.max(0, current));
                });
            } catch (Exception e) {
                ui.post(() -> hint.setText(UI.bi(Msg.BAD_PAGE)));
            }
        });
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            setResult(RESULT_OK, new Intent().putExtra(ReaderActivity.EXTRA_PAGE, pos));
            finish();
        });
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return count; }
        @Override public Object getItem(int i) { return i; }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int pos, View convert, ViewGroup parent) {
            LinearLayout cell;
            ImageView img;
            TextView num;
            if (convert == null) {
                cell = new LinearLayout(ThumbsActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                int p = UI.dp(ThumbsActivity.this, 4);
                cell.setPadding(p, p, p, p);
                img = new ImageView(ThumbsActivity.this);
                img.setScaleType(ImageView.ScaleType.FIT_CENTER);
                img.setBackgroundColor(Color.WHITE);
                cell.addView(img, new LinearLayout.LayoutParams(-1, UI.dp(ThumbsActivity.this, 170)));
                num = UI.text(ThumbsActivity.this, "", 20, UI.INK, true);
                num.setGravity(Gravity.CENTER);
                cell.addView(num, new LinearLayout.LayoutParams(-1, -2));
                cell.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            } else {
                cell = (LinearLayout) convert;
                img = (ImageView) cell.getChildAt(0);
                num = (TextView) cell.getChildAt(1);
            }
            num.setText(String.valueOf(pos + 1));
            cell.setContentDescription("Page " + (pos + 1));
            cell.setBackgroundColor(pos == current ? UI.GOLD : Color.TRANSPARENT);
            num.setTextColor(pos == current ? Color.WHITE : UI.INK);
            img.setTag(pos);
            Bitmap bmp = cache.get(pos);
            img.setImageBitmap(bmp);
            if (bmp == null && !exec.isShutdown()) {
                try {
                    exec.execute(() -> {
                        int first = grid.getFirstVisiblePosition(), last = grid.getLastVisiblePosition();
                        if (last > 0 && (pos < first - 3 || pos > last + 3)) return; // viewport only
                        PageSource s = source;
                        if (s == null) return;
                        try {
                            Bitmap t = s.render(pos, THUMB_PX);
                            ui.post(() -> { cache.put(pos, t); if (Integer.valueOf(pos).equals(img.getTag())) img.setImageBitmap(t); });
                        } catch (Throwable ignored) { }
                    });
                } catch (Exception ignored) { }
            }
            return cell;
        }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        final PageSource s = source;
        source = null;
        exec.shutdownNow();
        new Thread(() -> { if (s != null) s.close(); }).start();
    }
}
