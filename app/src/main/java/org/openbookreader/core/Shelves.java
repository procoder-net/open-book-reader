// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** F6.8: featured shelves = saved searches defined in a JSON asset (configurable, no code). */
public final class Shelves {
    private Shelves() { }

    public static final class Shelf {
        public final String title, query, lang;
        Shelf(String t, String q, String l) { title = t; query = q; lang = l; }
    }

    public static List<Shelf> parse(String json) throws org.json.JSONException {
        List<Shelf> out = new ArrayList<>();
        JSONArray a = new JSONObject(json).getJSONArray("shelves");
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            out.add(new Shelf(Sanitize.text(o.getString("title"), 60), o.getString("query"), o.optString("lang", "all")));
        }
        return out;
    }
}
