"""Compare the Chapter 9 examples with direct solutions on small inputs."""
import ast
from itertools import combinations, product
from pathlib import Path
from random import Random
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import advanced as alg
from lessons import SOURCE

checks = 0


def verify(actual, expected):
    global checks
    assert actual == expected, (actual, expected)
    checks += 1


def snippets():
    sections = SOURCE.with_name('advanced.md').read_text(encoding='utf8').split('\n## ')[1:]
    snippets = [part.split('```python\n')[1].split('```')[0] for part in sections if '```python' in part]
    verify(len(snippets), len(alg.ADVANCED))
    for text, (function, *cases) in zip(snippets, alg.ADVANCED):
        calls = ast.parse(text).body[1:]
        verify(len(calls), len(cases))
        for call, (inputs, expected) in zip(calls, cases):
            inner = call.value.args[0]
            verify(inner.func.id, function.__name__)
            params = []
            for value in inner.args:
                if isinstance(value, ast.Call):
                    verify(value.func.id, 'list')
                    params.append(list(ast.literal_eval(value.args[0])))
                else:
                    params.append(ast.literal_eval(value))
            verify(tuple(params), inputs)
            verify(function(*params), expected)


def windows():
    for size in range(1,7):
        spans = [(start,stop) for start in range(size) for stop in range(start+1,size+1)]
        for values in product((-1,0,2),repeat=size):
            parts = [values[start:stop] for start,stop in spans]
            totals = list(map(sum,parts))
            verify(alg.sums(values,[(start,stop-1) for start,stop in spans]),totals)
            kept = [value for value in values if value>=0]
            data = list(values)
            length = alg.compact(data)
            verify((length,data[:length]),(len(kept),kept))
            verify(alg.leaders(values),([max(values[:end]) for end in range(1,size+1)],size-1))
            sorted_values = sorted(values)
            for goal in range(-2,5):
                verify(alg.exact(values,goal),totals.count(goal))
                result = alg.pair(sorted_values,goal)
                verify(result is not None,any(sum(two)==goal for two in combinations(values,2)))
                if result:
                    first,last = result
                    verify(first<last and sorted_values[first]+sorted_values[last]==goal,True)
            for width in range(1,size+1):
                groups = [part for part in parts if len(part)==width]
                sums = list(map(sum,groups))
                verify(alg.fixed(values,width),(sums.index(max(sums)),max(sums)))
                verify(alg.maxima(values,width),list(map(max,groups)))
            if min(values)>=0:
                for goal in range(1,8):
                    verify(alg.shortest(values,goal),min((len(part) for part in parts if sum(part)>=goal),default=0))


def scenarios():
    rng = Random(202601)
    verify(alg.overload(list(range(0,6000,60)),[1]*100,1),(False,199))
    for _ in range(500):
        size = rng.randint(1,8)
        times = sorted(rng.sample(range(160),size))
        amounts = rng.choices(range(1,7),k=size)
        limit = rng.randrange(15)
        peak = max(sum(value for time,value in zip(times,amounts) if start<=time<start+60) for start in times)
        found,rounds = alg.overload(times,amounts,limit)
        verify(found,peak>limit)
        verify(rounds<=2*size-1,True)
        marks = rng.choices((0,1),k=size)
        chars = list('abcdefgh'[:size])
        verify(alg.expand(chars.copy(),marks),''.join('*'*flag+ch for flag,ch in zip(marks,chars)))
        lost = [pos for pos in range(1,size) if amounts[pos]<max(amounts[:pos])]
        verify(alg.contest(amounts),(max(pos for pos,val in enumerate(amounts) if val==max(amounts)),max(lost,default=-1)))
        schools = rng.choices(range(3),k=size)
        scores = sorted(amounts, reverse=True)
        verify(alg.ranks(schools,scores,3),[1+sum(other==school and score>value for other,score in zip(schools,scores))
                                          for school,value in zip(schools,scores)])
        bookings = [(time,time+value,value) for time,value in zip(times,amounts)]
        verify(alg.occupancy(166,bookings),[sum(value for start,end,value in bookings if start<=time<end) for time in range(166)])
        slots = sorted([(start//25,start//25+rng.randint(1,4),value) for start,value in zip(times,amounts)],key=lambda row:row[1])
        legal = [group for count in range(size+1) for group in combinations(slots,count)
                 if all(prev[1]<=following[0] for prev,following in zip(group,group[1:]))]
        verify(alg.income(slots),max(sum(row[2] for row in group) for group in legal))
        verify(len(alg.meetings([(start,end) for start,end,pay in slots])),max(map(len,legal)))
        link = [rng.randrange(-1,index) for index in range(size)]
        expected = []
        for index in range(size):
            distance = 0
            while link[index]!=-1:
                index = link[index]
                distance += 1
            expected.append(distance)
        verify(alg.distances(link),expected)
        levels = rng.choices((0,1),k=size)
        pending = set(range(size))
        order = []
        clock = waiting = 0
        while pending:
            clock = max(clock,min(times[index] for index in pending))
            job = min((index for index in pending if times[index]<=clock),key=lambda index:(levels[index],times[index]))
            waiting += clock-times[job]
            clock += amounts[job]
            order.append(job)
            pending.remove(job)
        verify(alg.schedule(times,amounts,levels),(order,waiting))
        capacity = 6
        free = rng.choices(range(capacity+1),k=size)
        queue = list(enumerate(free,1))
        chosen = []
        number = size
        for need in amounts:
            usable = [(group,space) for group,space in queue if space>=need]
            if usable:
                group,space = min(usable,key=lambda row:row[1])
                queue.remove((group,space))
            else:
                number += 1
                group,space = number,capacity
            queue.append((group,space-need))
            chosen.append(group)
        verify(alg.fit(free,amounts,capacity),chosen)


if __name__ == '__main__':
    snippets()
    windows()
    scenarios()
    print('PASS',checks,'advanced checks')
