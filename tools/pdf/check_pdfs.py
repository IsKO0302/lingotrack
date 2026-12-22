import sys, re, html, pymupdf
from html.parser import HTMLParser
src_html, pdfs = sys.argv[1], sys.argv[2:]
class Blocks(HTMLParser):
    TAGS = {'p','li','td','th','h1','h2','h3','div','span'}
    def __init__(s): super().__init__(); s.stack=[]; s.blocks=[]; s.heads=[]; s.cur=[]; s.style=0
    def handle_starttag(s,t,a):
        if t=='style': s.style=1
        if t in ('p','li','td','th','h1','h2','h3') or (t=='div' and ('class','box-title') in a):
            s.stack.append((t,len(s.cur)))
    def handle_endtag(s,t):
        if t=='style': s.style=0
        if s.stack and s.stack[-1][0]==t and (t!='div' or True):
            tag,start=s.stack.pop(); text=' '.join(''.join(s.cur[start:]).split())
            if text: (s.heads if tag=='th' else s.blocks).append(text)
    def handle_data(s,d):
        if not s.style: s.cur.append(d)
p=Blocks(); p.feed(open(src_html,encoding='utf-8').read())
norm=lambda t: re.sub(r'\s+','',t)
print('source blocks:', len(p.blocks), 'column names:', len(set(p.heads)))
for pdf in pdfs:
    d=pymupdf.open(pdf); text=norm(''.join(pg.get_text() for pg in d))
    pos=0; missing=[]
    for b in p.blocks:
        i=text.find(norm(b),pos)
        if i<0: missing.append(b)
        else: pos=i
    heads=[h for h in set(p.heads) if norm(h) not in text]
    print(pdf.split('/')[-1], 'pages', len(d), '| blocks found in order:', len(p.blocks)-len(missing), '/', len(p.blocks), '| column names missing:', heads)
    for m in missing[:8]: print('   MISSING:', m[:90])
    src_text=' '.join(p.blocks)
    for ch in sorted(set('çğıİöşüÇĞÖŞÜ✗✓') & set(src_text)): 
        if ch not in text: print('   char not in text:', ch)
