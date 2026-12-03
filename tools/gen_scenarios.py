"""Greedy pairwise covering array for the Open Book Reader dimension model (seed 7)."""
import itertools, random, csv, sys
random.seed(7)
D = {
 "D1_persona":["P1_elderly","P2_helper","P3_scholar","P4_lowband"],
 "D2_kind":["local_pdf","ia_stream","ia_download"],
 "D3_book_dir":["RTL","LTR"],
 "D4_ui_dir":["LTR_en","RTL_ur"],
 "D5_network":["fast","slow","offline","throttled"],
 "D6_zoom":["fit","zoomed"],
 "D7_screen":["portrait","landscape","tablet"],
 "D8_size":["small","typical","huge"],
 "D9_entry":["first_run","continue","library","bookmark","search"],
 "D10_night":["off","on"],
}
K=list(D)
def valid(r):
    if r.get("D2_kind")=="local_pdf" and r.get("D5_network") not in (None,"offline","fast"): return False  # network irrelevant -> normalised
    if r.get("D9_entry")=="search" and r.get("D2_kind")=="local_pdf": return False
    if r.get("D9_entry")=="search" and r.get("D5_network")=="offline": return False
    if r.get("D9_entry")=="first_run" and r.get("D6_zoom")=="zoomed": return False
    return True
pairs=set()
for a,b in itertools.combinations(K,2):
    for va in D[a]:
        for vb in D[b]:
            if valid({a:va,b:vb}): pairs.add((a,va,b,vb))
rows=[]
unc=set(pairs)
while unc:
    best=None;bs=-1
    for _ in range(400):
        r={k:random.choice(v) for k,v in D.items()}
        # seed with an uncovered pair
        a,va,b,vb=random.choice(list(unc)); r[a]=va; r[b]=vb
        if not valid(r): continue
        s=sum(1 for (x,vx,y,vy) in unc if r[x]==vx and r[y]==vy)
        if s>bs: bs=s;best=r
    rows.append(best)
    unc={p for p in unc if not (best[p[0]]==p[1] and best[p[2]]==p[3])}
triples=[
 {"D2_kind":"ia_stream","D5_network":"throttled","D9_entry":"continue"},
 {"D3_book_dir":"RTL","D6_zoom":"zoomed","D7_screen":"landscape"},
 {"D3_book_dir":"RTL","D4_ui_dir":"LTR_en","D6_zoom":"zoomed"},
 {"D3_book_dir":"LTR","D4_ui_dir":"RTL_ur","D9_entry":"bookmark"},
 {"D2_kind":"ia_download","D5_network":"offline","D8_size":"huge"},
 {"D1_persona":"P1_elderly","D9_entry":"first_run","D5_network":"slow"},
]
for t in triples:
    if not any(all(r[k]==v for k,v in t.items()) for r in rows):
        r=dict(rows[0]); r.update(t)
        for k in K:
            if k not in t:
                for v in D[k]:
                    r[k]=v
                    if valid(r): break
        assert valid(r); rows.append(r)
total=1
for v in D.values(): total*=len(v)
cov=sum(1 for p in pairs if any(r[p[0]]==p[1] and r[p[2]]==p[3] for r in rows))
with open("scenarios.csv","w",newline="") as f:
    w=csv.writer(f); w.writerow(["id"]+K)
    for i,r in enumerate(rows,1): w.writerow([f"S{i:02d}"]+[r[k] for k in K])
print("full_space",total,"valid_pairs",len(pairs),"covered",cov,"rows",len(rows))
