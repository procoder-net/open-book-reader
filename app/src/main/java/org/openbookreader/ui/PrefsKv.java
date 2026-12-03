// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.content.SharedPreferences;
import org.openbookreader.core.KeyValue;

/** KeyValue over SharedPreferences (apply() = async write, off the UI thread's disk path). */
final class PrefsKv implements KeyValue {
    private final SharedPreferences p;
    PrefsKv(SharedPreferences p) { this.p = p; }
    @Override public String getString(String k, String d) { return p.getString(k, d); }
    @Override public int getInt(String k, int d) { try { return p.getInt(k, d); } catch (ClassCastException e) { return d; } }
    @Override public void putString(String k, String v) { p.edit().putString(k, v).apply(); }
    @Override public void putInt(String k, int v) { p.edit().putInt(k, v).apply(); }
    @Override public void remove(String k) { p.edit().remove(k).apply(); }
    @Override public Iterable<String> keys() { return p.getAll().keySet(); }
}
