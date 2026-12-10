import sys, re, xml.etree.ElementTree as ET

mode, target = sys.argv[1], sys.argv[2]
doc = ET.parse('/tmp/ui.xml')
hits = []
for n in doc.iter('node'):
    text = n.get('text') or ''
    desc = n.get('content-desc') or ''
    ok = False
    if mode == 'exact':
        ok = (text == target or desc == target)
    elif mode == 'contains':
        ok = (target in text or target in desc)
    elif mode == 'class':
        ok = ((n.get('class') or '').endswith(target))
    if ok:
        m = re.findall(r'-?\d+', n.get('bounds'))
        x1, y1, x2, y2 = map(int, m[:4])
        if x2 <= x1 or y2 <= y1:
            continue  # zero-area semantic node, not tappable
        hits.append(((x1 + x2) // 2, (y1 + y2) // 2, n.get('clickable') == 'true'))
if hits:
    hits.sort(key=lambda h: not h[2])  # prefer clickable nodes
    print(f"{hits[0][0]} {hits[0][1]}")
    sys.exit(0)
sys.exit(1)
