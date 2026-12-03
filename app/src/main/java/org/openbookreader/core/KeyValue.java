// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

/** Storage port (SharedPreferences on device, a map in tests). */
public interface KeyValue {
    String getString(String key, String def);
    int getInt(String key, int def);
    void putString(String key, String value);
    void putInt(String key, int value);
    void remove(String key);
    Iterable<String> keys();
}
