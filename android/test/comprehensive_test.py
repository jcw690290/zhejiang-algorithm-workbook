"""Check the exam models against independent small-case calculations."""
from itertools import product
from pathlib import Path
from random import Random
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import comprehensive as c
from walkthrough import record

for fn, *examples in c.COMPREHENSIVE:
    visited = set()
    for example in examples:
        run = record(fn, *example)
        visited.update(frame['line'] for frame in run['frames'])
    import inspect
    lines = inspect.getsource(fn).splitlines()
    assert set(c.NOTES[fn]) <= {lines[i].strip() for i in visited}, fn

for n in range(1, 9):
    for flags in product('TF', repeat=n):
        size = flags.count('T')
        assert c.erase(list(flags)) == (size, flags[:size].count('F'))
        left = [int(f == 'T') for f in flags]
        assert c.passes(left[:]) == (sorted(left, reverse=True), min(size+1,n-1),
                                     sum(n-1-i for i in range(min(size+1,n-1))))
        a = [i for i, f in enumerate(flags) if f == 'T']
        b = sorted(set(range(n)) - set(a))
        assert c.merge_times(a[:], b) == (list(range(n)), n-b[0] if b else 0)

rng = Random(211)
for _ in range(500):
    m = rng.randint(1, 3)
    requests = [sorted(rng.sample(range(10), 2)) for i in range(8)]
    busy = [0] * 10
    expected = []
    for start, end in requests:
        ok = max(busy[start:end]) < m
        expected.append(ok)
        if ok:
            for t in range(start, end):
                busy[t] += 1
    assert c.book_slots(requests, m) == expected
    times = sorted(rng.sample(range(180), 8))
    reqs = [(t, rng.randint(1, 4)) for t in times]
    limit = rng.randint(3, 22)
    over, steps = c.overload(reqs, limit)
    assert over == any(sum(x for t, x in reqs if s <= t < s+60) > limit for s in times)
    assert steps <= 15
    scores = sorted([rng.randrange(5) for i in times], reverse=True)
    rows = [(rng.randrange(3), score) for score in scores]
    ranks = [1+sum(g == school and val > s for g, val in rows) for school, s in rows]
    assert c.ranks(3, rows) == ranks
    direct = [i for i in range(8) if ranks[i] <= 1]
    reserve = sorted(set(range(8)) - set(direct))
    target = rng.randint(1, 8)
    cutoff = scores[reserve[target-len(direct)-1]] if target > len(direct) else 6
    assert c.finalists(scores, direct, reserve, target) == [
        i for i in range(8) if i in direct or scores[i] >= cutoff]
    sizes = [rng.randint(1, 6) for i in range(4)]
    seats = [[2*i, 1, size] for i, size in enumerate(sizes)]
    out = []
    for club, need in reqs:
        choices = [(free, i) for i, free in enumerate(sizes) if free >= need]
        if choices:
            free, i = min(choices)
            start = seats[i][2] - free + 1
            out.append([club, 2*i, start, start+need-1])
            sizes[i] -= need
    assert c.lab_seats(seats, reqs) == out

assert c.overload([(t,1) for t in range(99)] + [(158,1)], 100) == (False,199)
print('PASS 36 examples, cue coverage, 510 binary inputs, 500 random scenarios and 199 rounds')
