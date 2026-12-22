# Frames of JavaFX per step of live-perf.ps1. Each "PULSE" line carries the wall time (Stamp.java) and its duration.
import re, sys, statistics
log, marks = sys.argv[1], sys.argv[2]
pulses = [(int(t), int(d)) for t, d in re.findall(r'^(\d{13}) PULSE: \d+ \[\d+ms:(\d+)ms\]',
          open(log, encoding='latin-1').read(), re.M)]
steps = [(int(l.split()[0]), l.split()[1]) for l in open(marks, encoding='utf-8-sig') if l.strip()]
print('%-20s %5s %6s %6s %6s %6s %6s %6s %9s' % ('step', 'secs', 'frames', 'median', 'p95', 'max', '>16ms', '>50ms', 'ms>50'))
total = []
for (start, name), (end, _) in zip(steps, steps[1:]):
    d = sorted(dur for t, dur in pulses if start <= t < end)
    if not d:
        print('%-20s %5.1f no frames' % (name, (end - start) / 1000)); continue
    total += d
    p95 = d[min(len(d) - 1, int(len(d) * 0.95))]
    print('%-20s %5.1f %6d %6d %6d %6d %6d %6d %9d' % (name, (end - start) / 1000, len(d), statistics.median(d), p95,
          d[-1], sum(x > 16 for x in d), sum(x > 50 for x in d), sum(x - 50 for x in d if x > 50)))
total.sort()
print('%-20s %5s %6d %6d %6d %6d %6d %6d %9d' % ('ALL STEPS', '', len(total), statistics.median(total),
      total[int(len(total) * 0.95)], total[-1], sum(x > 16 for x in total), sum(x > 50 for x in total),
      sum(x - 50 for x in total if x > 50)))
