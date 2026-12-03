// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import org.openbookreader.core.*;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Full-screen reader for any PageSource. Tap the page or the Menu button to show / hide controls. */
public class ReaderActivity extends Activity {
    static final String EXTRA_BOOK = "book", EXTRA_PAGE = "page";
    private static final int REQ_THUMBS = 10, REQ_BOOKMARKS = 11;
    private static final int MAX_HIRES = 2800;
    private static final long SCREEN_ON_MS = 10 * 60_000L;

    private Services svc;
    private Library lib;
    private Book book;
    private PageSource source;
    private int count = 0, current = 0;
    private PageView pageView;
    private TextView pageLabel, loading, chip, fitChip, titleLabel;
    private SeekBar seek;
    private Button bookmarkBtn, leftBtn, rightBtn, menuBtn;
    private View topBar, bottomBar, zoomBar;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LruCache<Integer, Bitmap> cache;
    private int renderWidth = 1200;
    private volatile int wanted = -1;
    private volatile int hiResToken = 0;
    private boolean menuShown = true;
    private final Runnable hiResCheck = this::maybeRenderHiRes;
    private final Runnable chipReset = this::updateChip;
    private final Runnable screenOff = () -> getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        svc = Services.get(this);
        UI.applySettings(this);
        lib = svc.library;
        book = lib.get(getIntent().getStringExtra(EXTRA_BOOK));
        if (book == null) { finish(); return; }
        int start = getIntent().getIntExtra(EXTRA_PAGE, -1);
        if (b != null) start = b.getInt(EXTRA_PAGE, start);
        current = start >= 0 ? start : lib.lastPage(book.id);
        Book opened = lib.markOpened(book.id); // keep the fresh copy: openSource() saves `book` later
        if (opened != null) book = opened;

        cache = new LruCache<Integer, Bitmap>(svc.bitmapBudgetBytes) {
            @Override protected int sizeOf(Integer k, Bitmap v) { return v.getByteCount(); }
        };
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams a = getWindow().getAttributes();
            a.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(a);
        }
        int sw = getResources().getDisplayMetrics().widthPixels, sh = getResources().getDisplayMetrics().heightPixels;
        renderWidth = Math.min(1400, Math.max(800, Math.min(sw, sh) + 200));
        buildUi();
        keepScreenOn();
        goFullScreen();
        openSource();
    }

    // ------------------------------------------------------------------ UI

    private boolean night() { return new Settings(this).night(); }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#1E1E1E"));

        pageView = new PageView(this);
        pageView.setRtl(book.rtl);
        pageView.setNight(night());
        pageView.setListener(new PageView.Listener() {
            @Override public void onTurn(PageTurn.Result r) {
                if (menuShown) setMenu(false);
                if (r == PageTurn.Result.NEXT) next(); else prev();
            }
            @Override public void onTap() { setMenu(!menuShown); }
            @Override public void onZoomChanged(float z) {
                fitChip.setVisibility(z > 1.05f && !menuShown ? View.VISIBLE : View.GONE);
                ui.removeCallbacks(hiResCheck);
                ui.postDelayed(hiResCheck, 300);
            }
        });
        root.addView(pageView, new FrameLayout.LayoutParams(-1, -1));

        loading = UI.text(this, "…", 21, Color.WHITE, true);
        loading.setGravity(Gravity.CENTER);
        loading.setPadding(UI.dp(this, 24), UI.dp(this, 16), UI.dp(this, 24), UI.dp(this, 16));
        loading.setBackground(UI.rounded(0xAA000000, 0, 16, this));
        loading.setOnClickListener(v -> { if (count > 0) showPage(current); else openSource(); });
        root.addView(loading, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        chip = UI.text(this, "", 17, Color.WHITE, true);
        chip.setBackground(UI.rounded(0x99000000, 0, 20, this));
        chip.setPadding(UI.dp(this, 16), UI.dp(this, 6), UI.dp(this, 16), UI.dp(this, 6));
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        cl.bottomMargin = UI.dp(this, 14);
        root.addView(chip, cl);

        fitChip = UI.text(this, UI.inline("⤢  پورا صفحہ", "⤢  Fit"), 18, Color.WHITE, true);
        fitChip.setBackground(UI.rounded(UI.GLASS, UI.GILT, 22, this));
        fitChip.setPadding(UI.dp(this, 18), UI.dp(this, 10), UI.dp(this, 18), UI.dp(this, 10));
        fitChip.setOnClickListener(v -> pageView.fit());
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        fl.topMargin = UI.dp(this, 16); fl.leftMargin = UI.dp(this, 16);
        fitChip.setVisibility(View.GONE);
        root.addView(fitChip, fl);

        // C2: an always-visible Menu button so the menu can never be lost.
        menuBtn = new Button(this);
        menuBtn.setText(UI.bi("☰ مینو\nMenu"));
        menuBtn.setAllCaps(false);
        menuBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        menuBtn.setTextColor(Color.WHITE);
        menuBtn.setStateListAnimator(null);
        menuBtn.setBackground(UI.rounded(UI.GLASS, UI.GILT, 16, this));
        menuBtn.setContentDescription("Menu");
        menuBtn.setOnClickListener(v -> setMenu(!menuShown));
        FrameLayout.LayoutParams ml = new FrameLayout.LayoutParams(UI.dp(this, 76), UI.dp(this, 60), Gravity.TOP | Gravity.RIGHT);
        ml.topMargin = UI.dp(this, 12); ml.rightMargin = UI.dp(this, 12);
        root.addView(menuBtn, ml);

        // ---- top bar
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(UI.GLASS);
        int p = UI.dp(this, 10);
        top.setPadding(p, p, UI.dp(this, 96), p);
        top.setClickable(true);
        TextView home = UI.text(this, "", 17, UI.VELLUM, true);
        home.setText(UI.bi("‹ کتابیں\nBooks"));
        home.setPadding(UI.dp(this, 6), UI.dp(this, 6), UI.dp(this, 16), UI.dp(this, 6));
        home.setContentDescription("Back to books");
        home.setOnClickListener(v -> finish());
        top.addView(home);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titleLabel = UI.text(this, "⁨" + book.title + "⁩", 16, UI.GILT_LIGHT, false);
        titleLabel.setSingleLine(true);
        pageLabel = UI.text(this, "", 22, UI.VELLUM, true);
        titles.addView(titleLabel);
        titles.addView(pageLabel);
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        topBar = top;
        root.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        root.bringChildToFront(menuBtn);

        // ---- zoom buttons
        LinearLayout zoom = new LinearLayout(this);
        zoom.setOrientation(LinearLayout.VERTICAL);
        zoom.addView(roundButton("+", "Zoom in", v -> pageView.zoomIn()));
        zoom.addView(roundButton("−", "Zoom out", v -> pageView.zoomOut()));
        Button fit = roundButton("Fit", "Fit page", v -> pageView.fit());
        fit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        zoom.addView(fit);
        FrameLayout.LayoutParams zlp = new FrameLayout.LayoutParams(-2, -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        zlp.rightMargin = UI.dp(this, 10);
        zlp.bottomMargin = UI.dp(this, 120);
        zoomBar = zoom;
        root.addView(zoom, zlp);

        // ---- bottom panel: absolute left/right, independent of phone language (C4)
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        bottom.setBackgroundColor(UI.GLASS);
        bottom.setPadding(UI.dp(this, 6), UI.dp(this, 2), UI.dp(this, 6), UI.dp(this, 10));
        bottom.setClickable(true);

        LinearLayout seekRow = new LinearLayout(this);
        seekRow.setGravity(Gravity.CENTER_VERTICAL);
        Button stepL = smallStep("‹", "One page left");
        Button stepR = smallStep("›", "One page right");
        seek = new SeekBar(this);
        seek.setPadding(UI.dp(this, 20), UI.dp(this, 16), UI.dp(this, 20), UI.dp(this, 16));
        seek.getThumb().setTint(UI.GILT);
        seek.getProgressDrawable().setTint(UI.GILT);
        seek.setContentDescription("Page slider");
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            int startProgress;
            @Override public void onProgressChanged(SeekBar s, int v, boolean fromUser) {
                if (fromUser) pageLabel.setText(pageText(v));
            }
            @Override public void onStartTrackingTouch(SeekBar s) { startProgress = s.getProgress(); }
            @Override public void onStopTrackingTouch(SeekBar s) {
                if (s.getProgress() != startProgress) showPage(s.getProgress()); // fetch on release only (X5)
            }
        });
        seekRow.addView(stepL, new LinearLayout.LayoutParams(UI.dp(this, 56), UI.dp(this, 56)));
        seekRow.addView(seek, new LinearLayout.LayoutParams(0, -2, 1));
        seekRow.addView(stepR, new LinearLayout.LayoutParams(UI.dp(this, 56), UI.dp(this, 56)));
        stepL.setOnClickListener(v -> { if (book.rtl) next(); else prev(); });
        stepR.setOnClickListener(v -> { if (book.rtl) prev(); else next(); });
        bottom.addView(seekRow);

        LinearLayout row1 = new LinearLayout(this);
        row1.setBaselineAligned(false);
        leftBtn = UI.button(this, "", UI.GILT, UI.INK);
        rightBtn = UI.button(this, "", UI.GILT, UI.INK);
        leftBtn.setOnClickListener(v -> { if (PageTurn.nextIsLeft(book.rtl)) next(); else prev(); });
        rightBtn.setOnClickListener(v -> { if (PageTurn.nextIsLeft(book.rtl)) prev(); else next(); });
        Button go = UI.darkButton(this, "صفحہ نمبر\nGo to page", false);
        go.setOnClickListener(v -> goToPageDialog());
        row1.addView(leftBtn, UI.weight(this, 1, 4));
        row1.addView(go, UI.weight(this, 1, 4));
        row1.addView(rightBtn, UI.weight(this, 1, 4));
        bottom.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setBaselineAligned(false);
        bookmarkBtn = UI.darkButton(this, "", true);
        bookmarkBtn.setOnClickListener(v -> bookmarkDialog());
        Button marks = UI.darkButton(this, "★ فہرست\nList", false);
        marks.setOnClickListener(v -> startActivityForResult(new Intent(this, BookmarksActivity.class).putExtra("pick", true), REQ_BOOKMARKS));
        Button pages = UI.darkButton(this, "▦ صفحات\nPages", false);
        pages.setOnClickListener(v -> {
            if (count == 0) return;
            startActivityForResult(new Intent(this, ThumbsActivity.class).putExtra(EXTRA_BOOK, book.id).putExtra(EXTRA_PAGE, current), REQ_THUMBS);
        });
        Button more = UI.darkButton(this, "⋯ مزید\nMore", false);
        more.setOnClickListener(v -> moreMenu());
        for (Button x : new Button[]{bookmarkBtn, marks, pages, more}) {
            x.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            row2.addView(x, UI.weight(this, 1, 4));
        }
        bottom.addView(row2);
        bottomBar = bottom;
        root.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        final int basePad = UI.dp(this, 10);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int cut = 0;
            if (Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) cut = insets.getDisplayCutout().getSafeInsetTop();
            topBar.setPadding(basePad, basePad + cut, UI.dp(this, 96), basePad);
            ((FrameLayout.LayoutParams) menuBtn.getLayoutParams()).topMargin = UI.dp(this, 12) + cut;
            return insets;
        });
        setContentView(root);
        chip.setVisibility(View.GONE);
        applyDirectionLabels();
        updateBookmarkBtn();
    }

    private void applyDirectionLabels() {
        pageView.setRtl(book.rtl);
        if (book.rtl) {
            leftBtn.setText(UI.bi("◀  اگلا\nNext"));
            rightBtn.setText(UI.bi("پچھلا  ▶\nPrevious"));
        } else {
            leftBtn.setText(UI.bi("◀  پچھلا\nPrevious"));
            rightBtn.setText(UI.bi("اگلا  ▶\nNext"));
        }
        leftBtn.setContentDescription(book.rtl ? "Next page" : "Previous page");
        rightBtn.setContentDescription(book.rtl ? "Previous page" : "Next page");
        // Slider: page 1 sits on the side where the book starts.
        seek.setRotationY(book.rtl ? 180f : 0f);
    }

    private Button roundButton(String label, String desc, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setContentDescription(desc);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(Color.WHITE);
        b.setPadding(0, 0, 0, 0);
        b.setStateListAnimator(null);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(UI.GLASS);
        g.setStroke(UI.dp(this, 2), UI.GILT);
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x55FFFFFF), g, null));
        b.setOnClickListener(l);
        int s = UI.dp(this, 64);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.setMargins(0, UI.dp(this, 6), 0, UI.dp(this, 6));
        b.setLayoutParams(lp);
        return b;
    }

    private Button smallStep(String label, String desc) {
        Button b = UI.darkButton(this, label, true);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        b.setMinHeight(0);
        b.setPadding(0, 0, 0, 0);
        b.setContentDescription(desc);
        return b;
    }

    private String pageText(int page) { return UI.pageOf(page + 1, count); }

    private void setMenu(boolean show) {
        menuShown = show;
        for (View v : new View[]{topBar, bottomBar, zoomBar}) {
            v.animate().cancel();
            if (show) { v.setVisibility(View.VISIBLE); v.setAlpha(0f); v.animate().alpha(1f).setDuration(150).start(); }
            else v.animate().alpha(0f).setDuration(150).withEndAction(() -> v.setVisibility(View.GONE)).start();
        }
        chip.setVisibility(show ? View.GONE : View.VISIBLE);
        fitChip.setVisibility(!show && pageView.getZoom() > 1.05f ? View.VISIBLE : View.GONE);
        if (!show) {
            android.content.SharedPreferences sp = getSharedPreferences("ui", MODE_PRIVATE);
            int shown = sp.getInt("hintCount", 0);
            if (shown < 5) { // C2: hint on the first 5 hides, 4 s each
                sp.edit().putInt("hintCount", shown + 1).apply();
                chip.setText(UI.bi(Msg.MENU_HINT));
                ui.removeCallbacks(chipReset);
                ui.postDelayed(chipReset, 4000);
            } else updateChip();
        }
        goFullScreen();
    }

    private void updateChip() { if (count > 0) chip.setText((current + 1) + "  /  " + count); }

    @SuppressWarnings("deprecation")
    private void goFullScreen() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) goFullScreen(); }

    private void keepScreenOn() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ui.removeCallbacks(screenOff);
        ui.postDelayed(screenOff, SCREEN_ON_MS); // C2-12
    }

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) keepScreenOn();
        return super.dispatchTouchEvent(ev);
    }

    // ------------------------------------------------------------------ opening

    private void showMessage(String m) { loading.setText(UI.bi(m)); loading.setVisibility(View.VISIBLE); }

    private void openSource() {
        showMessage("…");
        final Book b = book;
        exec.execute(() -> {
            PageSource src = null;
            String error = null;
            try {
                if (b.isIa()) {
                    long day = 24L * 3600_000L;
                    if (System.currentTimeMillis() - b.lastChecked > day) {
                        try { // L1 rights gate, at most once a day
                            Ia.Item item = Ia.parseMetadata(b.iaId, IaClient.getJson(svc, Ia.metadataUrl(b.iaId)));
                            b.lastChecked = System.currentTimeMillis();
                            b.blocked = item.blockedReason;
                            if (b.blocked != null) svc.pageCache.removePrefix(b.iaId + "_");
                        } catch (IOException e) { /* offline: keep last known state */ }
                    }
                    if (b.blocked != null) throw new IOException("blocked");
                    if (b.isDownloaded()) {
                        try { src = new PdfPageSource(this, b.localPath); } catch (IOException e) { b.downloadState = "none"; b.localPath = null; }
                    }
                    if (src == null) {
                        if (b.pages <= 0) b.pages = Ia.parseManifest(IaClient.getJson(svc, Ia.manifestUrl(b.iaId))).count;
                        if (b.pages <= 0) throw new IOException("noimages");
                        src = new IaPageSource(svc.fetcher, b.iaId, b.pages);
                    }
                } else {
                    src = new PdfPageSource(this, b.uri);
                    b.pages = src.count();
                }
                b.openFailures = 0;
            } catch (PdfPageSource.LockedException e) {
                error = Msg.LOCKED_PDF;
                b.openFailures++;
            } catch (PdfPageSource.DamagedException e) {
                svc.lastError = String.valueOf(e.getMessage());
                error = Msg.DAMAGED;
                b.openFailures++;
            } catch (Exception e) {
                svc.lastError = String.valueOf(e.getMessage());
                if ("blocked".equals(e.getMessage())) error = Msg.BLOCKED;
                else if ("noimages".equals(e.getMessage())) error = Msg.NO_IMAGES;
                else if (b.isIa()) error = Msg.NET_ERROR + "\n\n" + Msg.TAP_RETRY;
                else error = Msg.MOVED;
                b.openFailures++; // X8d
            }
            lib.update(b);
            final PageSource s = src;
            final String err = error;
            ui.post(() -> {
                if (isDestroyed()) { if (s != null) s.close(); return; }
                if (s == null) { android.util.Log.i("OBR", "open-failed " + svc.lastError); showMessage(err); return; }
                source = s;
                count = s.count();
                seek.setMax(Math.max(0, count - 1));
                showPage(Math.max(0, Math.min(current, count - 1)));
            });
        });
    }

    // ------------------------------------------------------------------ pages

    private void next() {
        if (count == 0) return;
        if (current < count - 1) showPage(current + 1); else UI.toast(this, Msg.LAST_PAGE);
    }

    private void prev() {
        if (count == 0) return;
        if (current > 0) showPage(current - 1); else UI.toast(this, Msg.FIRST_PAGE);
    }

    private void showPage(int page) {
        if (source == null || count == 0) return;
        page = Math.max(0, Math.min(count - 1, page));
        current = page;
        wanted = page;
        hiResToken++;
        lib.setLastPage(book.id, page);
        pageLabel.setText(pageText(page));
        pageView.setContentDescription("Page " + (page + 1) + " of " + count + ", " + book.title); // X14
        ui.removeCallbacks(chipReset);
        updateChip();
        seek.setProgress(page);
        updateBookmarkBtn();

        final long t0 = android.os.SystemClock.elapsedRealtime();
        Bitmap cached = cache.get(page);
        if (cached == null && source instanceof IaPageSource) cached = ((IaPageSource) source).renderCached(page, renderWidth);
        if (cached != null) {
            cache.put(page, cached);
            loading.setVisibility(View.GONE);
            pageView.showNewPage(cached);
            android.util.Log.i("OBR", "shown page=" + page + " ms=" + (android.os.SystemClock.elapsedRealtime() - t0) + " cached=1");
            afterPageShown(page);
            return;
        }
        showMessage(Msg.two("صفحہ " + (page + 1) + " کھل رہا ہے…", "Loading page " + (page + 1) + "…"));
        final int pg = page;
        final PageSource src = source;
        exec.execute(() -> {
            if (wanted != pg) return;
            String err = null;
            Bitmap bmp = null;
            try { bmp = render(src, pg, renderWidth); }
            catch (PageFetcher.PageException e) { err = messageFor(e); }
            catch (Exception e) { err = Msg.BAD_PAGE; }
            final Bitmap fb = bmp;
            final String fe = err;
            ui.post(() -> {
                if (fb != null) cache.put(pg, fb);
                if (wanted != pg) return;
                if (fb == null) { showMessage(fe + "\n\n" + Msg.TAP_RETRY); return; }
                loading.setVisibility(View.GONE);
                pageView.showNewPage(fb);
                android.util.Log.i("OBR", "shown page=" + pg + " ms=" + (android.os.SystemClock.elapsedRealtime() - t0) + " cached=0 w=" + fb.getWidth());
                afterPageShown(pg);
            });
        });
    }

    private Bitmap render(PageSource src, int pg, int w) throws IOException, InterruptedException {
        try { return src.render(pg, w); }
        catch (OutOfMemoryError oom) { ui.post(cache::evictAll); return src.render(pg, w / 2); }
    }

    private String messageFor(PageFetcher.PageException e) {
        svc.lastError = e.kind + " " + e.getMessage();
        switch (e.kind) {
            case OFFLINE: return Msg.OFFLINE_PAGE;
            case MISSING: return Msg.MISSING_PAGE;
            case BUSY: return Msg.BUSY;
            case BLOCKED: return Msg.BLOCKED;
            default: return Msg.BAD_PAGE;
        }
    }

    private boolean dataSaverOn() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        return Build.VERSION.SDK_INT >= 24 && cm != null
                && cm.getRestrictBackgroundStatus() == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED;
    }

    private void afterPageShown(int page) {
        if (!(source.isRemote() && dataSaverOn())) prefetch(page); // C2-12
        ui.removeCallbacks(hiResCheck);
        ui.postDelayed(hiResCheck, 250);
    }

    private void prefetch(int page) {
        final PageSource src = source;
        for (int pg : new int[]{page + 1, page - 1}) {
            if (pg < 0 || pg >= count || cache.get(pg) != null) continue;
            exec.execute(() -> {
                if (Math.abs(wanted - pg) > 1) return;
                try { Bitmap b = render(src, pg, renderWidth); ui.post(() -> cache.put(pg, b)); } catch (Exception ignored) { }
            });
        }
    }

    private void maybeRenderHiRes() {
        Bitmap cur = pageView.getBitmap();
        if (cur == null || source == null) return;
        float z = pageView.getZoom();
        int needed = Math.min(MAX_HIRES, Math.round(pageView.getWidth() * z * 1.1f));
        if (z <= 1.15f || needed <= cur.getWidth() * 1.15f) return;
        final int token = hiResToken, pg = current;
        final PageSource src = source;
        exec.execute(() -> {
            if (token != hiResToken) return;
            try {
                Bitmap hi = src.render(pg, needed);
                ui.post(() -> { if (token == hiResToken && pg == current) pageView.replaceBitmap(hi); });
            } catch (Throwable ignored) { }
        });
    }

    // ------------------------------------------------------------------ menu actions

    private void moreMenu() {
        Sheet.menu(this, "مزید\nMore", "\u2068" + book.title + "\u2069",
                new Sheet.Item("⇄", book.rtl ? "سمت: دائیں سے بائیں — بدلیں\nDirection: right-to-left — change" : "سمت: بائیں سے دائیں — بدلیں\nDirection: left-to-right — change", this::flipDirection),
                Sheet.Item.checked("☾", "رات کے رنگ\nNight colours", night(), () -> { new Settings(this).setNight(!night()); pageView.setNight(night()); }),
                new Sheet.Item("⟲", "عام منظر\nNormal view (reset zoom and colours)", this::normalView),
                new Sheet.Item("?", "مدد\nGet help (share details with family)", this::shareHelp),
                new Sheet.Item("⚙", "ترتیبات\nSettings", () -> startActivity(new Intent(this, SettingsActivity.class))))
                .setOnDismissListener(x -> goFullScreen());
    }

    private void flipDirection() {
        book.rtl = !book.rtl;
        lib.update(book);
        applyDirectionLabels();
        if (pageView.getBitmap() != null) pageView.showNewPage(pageView.getBitmap());
        FrameLayout host = (FrameLayout) pageView.getParent();
        UI.snackbar(this, host, book.rtl ? Msg.two("اب دائیں سے بائیں", "Now right-to-left") : Msg.two("اب بائیں سے دائیں", "Now left-to-right"),
                "واپس · Undo", this::flipDirection, 5000);
    }

    /** F7.5: one tap back to a known state. */
    private void normalView() {
        new Settings(this).setNight(false);
        pageView.setNight(false);
        pageView.fit();
        setMenu(true);
    }

    /** F7.4: plain diagnostic text, no personal data (X2), via the share sheet. */
    private void shareHelp() {
        long cacheKb = svc.pageCache.size() / 1024;
        long freeMb = getFilesDir().getUsableSpace() >> 20;
        String text = "Open Book Reader " + svc.version + " · Android " + Build.VERSION.RELEASE + "\n"
                + "Book: " + book.title + " (" + book.kind + ")\n"
                + "Page " + (current + 1) + "/" + count + " · " + (book.rtl ? "RTL" : "LTR")
                + " · zoom " + String.format(java.util.Locale.ROOT, "%.1f", pageView.getZoom()) + " · night " + night() + "\n"
                + "Last error: " + svc.lastError + "\nCache " + cacheKb + " KB · free " + freeMb + " MB";
        if (text.length() > 600) text = text.substring(0, 600);
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), UI.inline("مدد", "Get help")));
    }

    private void updateBookmarkBtn() {
        boolean marked = count > 0 && lib.findBookmark(book.id, current) != null;
        bookmarkBtn.setText(UI.bi(marked ? "★ محفوظ\nSaved" : "☆ بک مارک\nBookmark"));
    }

    private void bookmarkDialog() {
        if (count == 0) return;
        Library.Bookmark existing = lib.findBookmark(book.id, current);
        if (existing != null) {
            Sheet.menu(this, UI.pageOf(current + 1, 0), existing.label.isEmpty() ? null : "★ " + existing.label,
                    new Sheet.Item("★", "بک مارک رکھیں\nKeep bookmark", null),
                    Sheet.Item.danger("✕", "بک مارک ہٹائیں\nRemove bookmark", () -> { lib.removeBookmark(book.id, current); updateBookmarkBtn(); }))
                    .setOnDismissListener(x -> goFullScreen());
            return;
        }
        Sheet.input(this, "بک مارک — صفحہ " + (current + 1) + "\nBookmark page " + (current + 1),
                UI.inline("نام (اختیاری)", "Name (optional)"), false, Library.MAX_LABEL, "محفوظ کریں\nSave", text -> {
                    lib.addBookmark(book.id, current, text);
                    updateBookmarkBtn();
                    UI.toast(this, Msg.SAVED);
                    goFullScreen();
                });
    }

    private void goToPageDialog() {
        if (count == 0) return;
        Sheet.input(this, "صفحہ نمبر\nGo to page (1 – " + count + ")", "1 – " + count, true, 7, "جائیں\nGo",
                text -> { jump(text); goFullScreen(); });
    }

    private void jump(String s) {
        int n = Digits.parsePage(s, count);
        if (n < 1) { UI.toast(this, Msg.pageRange(count)); return; }
        showPage(n - 1);
    }



    // ------------------------------------------------------------------ system

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        boolean vol = new Settings(this).volumeKeys();
        if (vol && keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) { next(); return true; }
        if (vol && keyCode == KeyEvent.KEYCODE_VOLUME_UP) { prev(); return true; }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        int page = data.getIntExtra(EXTRA_PAGE, -1);
        String id = data.getStringExtra(EXTRA_BOOK);
        if (id != null && !id.equals(book.id)) {
            startActivity(new Intent(this, ReaderActivity.class).putExtra(EXTRA_BOOK, id).putExtra(EXTRA_PAGE, page));
            finish();
            return;
        }
        if (page >= 0) showPage(page);
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_MODERATE) { // X9: keep only the current page
            Bitmap cur = cache.get(current);
            cache.evictAll();
            if (cur != null) cache.put(current, cur);
        }
    }

    @Override protected void onResume() { super.onResume(); goFullScreen(); if (source != null) updateBookmarkBtn(); }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); out.putInt(EXTRA_PAGE, current); }

    @Override protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacksAndMessages(null);
        final PageSource s = source;
        source = null;
        exec.execute(() -> { if (s != null) s.close(); });
        exec.shutdown();
    }
}
