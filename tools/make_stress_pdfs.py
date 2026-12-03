#!/usr/bin/env python3
"""Generate stress PDFs (no dependencies): huge page count, giant page size, mixed sizes, corrupt files."""
import sys, os, zlib

def write_pdf(path, pages):
    """pages: list of (width_pt, height_pt, text_lines)."""
    objs = []  # index = object number - 1
    def add(b): objs.append(b); return len(objs)
    font = add(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
    pages_obj_num = len(objs) + 1 + 2 * len(pages)  # placeholder computed later
    kids = []
    content_ids = []
    for (w, h, lines) in pages:
        y = h - 72
        ops = [b"BT /F1 %d Tf" % max(12, int(min(w, h) / 30))]
        for ln in lines:
            ops.append(b"1 0 0 1 72 %d Tm (%s) Tj" % (int(y), ln.encode("latin-1", "replace")))
            y -= max(16, min(w, h) / 25)
        ops.append(b"ET")
        # a frame so the page is visibly bounded
        ops.append(b"4 w 20 20 %d %d re S" % (int(w - 40), int(h - 40)))
        data = zlib.compress(b"\n".join(ops))
        cid = add(b"<< /Length %d /Filter /FlateDecode >>\nstream\n" % len(data) + data + b"\nendstream")
        content_ids.append((cid, w, h))
    pages_num = len(objs) + 1 + len(pages)
    for cid, w, h in content_ids:
        kids.append(add(b"<< /Type /Page /Parent %d 0 R /MediaBox [0 0 %d %d] /Resources << /Font << /F1 %d 0 R >> >> /Contents %d 0 R >>" % (pages_num, w, h, font, cid)))
    pn = add(b"<< /Type /Pages /Count %d /Kids [%s] >>" % (len(kids), b" ".join(b"%d 0 R" % k for k in kids)))
    assert pn == pages_num
    cat = add(b"<< /Type /Catalog /Pages %d 0 R >>" % pn)
    out = bytearray(b"%PDF-1.4\n%\xe2\xe3\xcf\xd3\n")
    offs = []
    for i, o in enumerate(objs, 1):
        offs.append(len(out)); out += b"%d 0 obj\n" % i + o + b"\nendobj\n"
    x = len(out)
    out += b"xref\n0 %d\n0000000000 65535 f \n" % (len(objs) + 1)
    for o in offs: out += b"%010d 00000 n \n" % o
    out += b"trailer\n<< /Size %d /Root %d 0 R >>\nstartxref\n%d\n%%%%EOF\n" % (len(objs) + 1, cat, x)
    open(path, "wb").write(out)

d = sys.argv[1] if len(sys.argv) > 1 else "."
os.makedirs(d, exist_ok=True)
write_pdf(os.path.join(d, "stress_3000_pages.pdf"),
          [(595, 842, [f"Stress test page {i+1} of 3000", "The quick brown fox jumps over the lazy dog."]) for i in range(3000)])
write_pdf(os.path.join(d, "stress_giant_page.pdf"),
          [(14400, 14400, ["Giant 200-inch page (14400 x 14400 pt)", f"Page {i+1}"]) for i in range(3)])
write_pdf(os.path.join(d, "stress_mixed_sizes.pdf"),
          [((300, 2000) if i % 3 == 0 else (2000, 300) if i % 3 == 1 else (595, 842))[0:2] + ([f"Mixed size page {i+1}"],) for i in range(60)])
open(os.path.join(d, "stress_corrupt.pdf"), "wb").write(b"%PDF-1.4\nthis is not really a pdf\n" + os.urandom(4096))
open(os.path.join(d, "stress_empty.pdf"), "wb").write(b"")
print("ok")
