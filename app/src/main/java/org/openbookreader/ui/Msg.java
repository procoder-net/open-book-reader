// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

/** X3 / C6: every user-facing message in Urdu + English (Urdu first line). */
final class Msg {
    private Msg() { }
    static String two(String ur, String en) { return ur + "\n" + en; }

    static final String LAST_PAGE = two("یہ آخری صفحہ ہے", "This is the last page");
    static final String FIRST_PAGE = two("یہ پہلا صفحہ ہے", "This is the first page");
    static final String OFFLINE_PAGE = two("انٹرنیٹ نہیں۔ یہ صفحہ ابھی محفوظ نہیں", "No internet. This page isn't saved yet");
    static final String MISSING_PAGE = two("یہ صفحہ آرکائیو کی کاپی میں نہیں", "This page is missing in the archive copy");
    static final String BUSY = two("آرکائیو مصروف ہے، دوبارہ کوشش جاری…", "Archive is busy, retrying…");
    static final String BLOCKED = two("یہ کتاب اب آرکائیو پر دستیاب نہیں", "This book is no longer available from the Archive");
    static final String BAD_PAGE = two("یہ صفحہ نہیں دکھایا جا سکتا", "This page can't be shown");
    static final String LOCKED_PDF = two("یہ PDF مقفل ہے", "This PDF is locked");
    static final String DAMAGED = two("یہ PDF خراب ہے یا اصل PDF نہیں", "This PDF is damaged or is not a real PDF");
    static final String MOVED = two("یہ فائل منتقل ہو گئی ہے۔ دوبارہ تلاش کریں", "This file was moved. Find it again");
    static final String TAP_RETRY = two("دوبارہ کوشش کے لیے ٹیپ کریں", "Tap to retry");
    static final String MENU_HINT = two("مینو کے لیے صفحے پر ٹیپ کریں", "Tap the page for menu");
    static final String SAVED = two("بک مارک محفوظ ★", "Bookmark saved ★");
    static final String NOT_SAVED = two("محفوظ نہ ہو سکا، دوبارہ کوشش کریں", "Couldn't save. Please try again");
    static final String NO_RESULTS = two("کوئی کتاب نہیں ملی۔ کم الفاظ آزمائیں", "No books found. Try fewer words");
    static final String WIDENED = two("اس زبان میں کچھ نہیں ملا — سب زبانوں کے نتائج", "Nothing in that language — showing all languages");
    static final String NET_ERROR = two("انٹرنیٹ کا مسئلہ۔ دوبارہ کوشش کریں", "Network problem. Please try again");
    static final String NO_IMAGES = two("اسے پڑھنے کے لیے ڈاؤن لوڈ کریں", "Download this book to read it");
    static final String CANT_READ = two("یہ کتاب یہاں نہیں پڑھی جا سکتی", "This item can't be read here");
    static final String NO_SPACE = two("جگہ کم ہے", "Not enough space");
    static final String DL_FAILED = two("ڈاؤن لوڈ ناکام — دوبارہ کوشش کریں", "Download failed — retry");
    static String pageRange(int n) { return two("براہِ کرم 1 سے " + n + " تک صفحہ لکھیں", "Please enter a page from 1 to " + n); }
}
