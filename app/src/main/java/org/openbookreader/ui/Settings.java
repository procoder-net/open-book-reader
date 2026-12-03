// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.content.Context;
import android.content.SharedPreferences;

/** Configuration registry (section 3): every setting has a default and a guardrail. */
final class Settings {
    private final SharedPreferences p;
    Settings(Context c) { p = c.getApplicationContext().getSharedPreferences("ui", Context.MODE_PRIVATE); }

    boolean defaultRtl() { return p.getBoolean("defaultRtl", true); }      // owner decision: RTL
    void setDefaultRtl(boolean v) { p.edit().putBoolean("defaultRtl", v).apply(); }
    /** App language: "en" (default), "ur" (Urdu, mirrored RTL), "both" (Urdu + English). */
    String appLanguage() { return p.getString("appLanguage", "en"); }
    void setAppLanguage(String v) { p.edit().putString("appLanguage", v).apply(); }
    boolean largeText() { return p.getBoolean("largeText", false); }
    void setLargeText(boolean v) { p.edit().putBoolean("largeText", v).apply(); }
    boolean night() { return p.getBoolean("night", false); }
    void setNight(boolean v) { p.edit().putBoolean("night", v).apply(); }
    boolean volumeKeys() { return p.getBoolean("volumeKeys", true); }
    void setVolumeKeys(boolean v) { p.edit().putBoolean("volumeKeys", v).apply(); }
    boolean wifiOnly() { return p.getBoolean("wifiOnly", true); }
    void setWifiOnly(boolean v) { p.edit().putBoolean("wifiOnly", v).apply(); }
}
