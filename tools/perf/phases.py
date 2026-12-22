# Time per phase of the frames inside one step: CSS, layout, painting, presenting, waiting
import re, sys, collections
log, marks, step = sys.argv[1], sys.argv[2], sys.argv[3]
steps = [(int(l.split()[0]), l.split()[1]) for l in open(marks, encoding='utf-8-sig') if l.strip()]
i = [n for _, n in steps].index(step); start, end = steps[i][0], steps[i + 1][0]
text = open(log, encoding='latin-1').read()
blocks = re.split(r'\n(?=\d{13} PULSE)', text)
phase = collections.Counter(); counters = collections.Counter(); n = 0
for b in blocks:
    m = re.match(r'(\d{13}) PULSE', b)
    if not m or not start <= int(m.group(1)) < end: continue
    n += 1
    for ms, name in re.findall(r'\((?!-)\d+ \+(\d+)ms\): (.+)', b): phase[name.strip()] += int(ms)
    for name, v in re.findall(r'\t([A-Za-z][^:\n]+): (\d+)', b): counters[name.strip()] += int(v)
print(step, n, 'frames; ms per frame by phase:')
for k, v in phase.most_common(10): print('  %-40s %7.1f' % (k, v / n))
print(' counters per frame:')
for k, v in counters.most_common(12): print('  %-45s %8.1f' % (k, v / n))
