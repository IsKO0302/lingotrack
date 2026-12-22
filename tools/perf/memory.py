# Heap after each collection, collection pauses and the load of the processor, from a flight recording
import json, sys
ev = json.load(open(sys.argv[1], encoding='utf-8'))['recording']['events']
def ms(d):
    d = d.replace('PT', '')
    return float(d[:-1]) * 1000 if d.endswith('S') else 0.0
heap = [v['values']['heapUsed'] // 2**20 for v in ev if v['type'] == 'jdk.GCHeapSummary' and v['values']['when'] == 'After GC']
pauses = sorted(ms(v['values']['duration']) for v in ev if v['type'] == 'jdk.GCPhasePause')
cpu = [v['values']['jvmUser'] + v['values']['jvmSystem'] for v in ev if v['type'] == 'jdk.CPULoad']
print('heap after GC, MB: first %s, last 5 %s, max %d' % (heap[:3], heap[-5:], max(heap)))
print('GC pauses: %d, longest %.1f ms, total %.0f ms' % (len(pauses), pauses[-1], sum(pauses)))
print('JVM CPU (share of all cores): average %.3f, max %.3f' % (sum(cpu) / len(cpu), max(cpu)))
