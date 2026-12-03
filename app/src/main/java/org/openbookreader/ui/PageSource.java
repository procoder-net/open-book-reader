// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.graphics.Bitmap;
import java.io.IOException;

/** I0 port: anything that can supply page images. The reader only talks to this. */
interface PageSource {
    int count();
    /** Render page i at about widthPx wide. Never returns a bitmap with a long edge over 2,800 px (X8). */
    Bitmap render(int index, int widthPx) throws IOException, InterruptedException;
    boolean isRemote();
    void close();
    int MAX_EDGE = 2800;
}
