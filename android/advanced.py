def leaders(scores):
    record = []
    checks = 0
    for score in scores:
        if not record:
            record.append(score)
        else:
            checks += 1
            record.append(max(score, record[-1]))
    return record, checks


def pair(values, target):
    left, right = 0, len(values)-1
    while left < right:
        total = values[left]+values[right]
        if total == target:
            return left, right
        if total < target:
            left += 1
        else:
            right -= 1
    return None


def compact(values):
    write = 0
    for read in range(len(values)):
        if values[read] >= 0:
            values[write] = values[read]
            write += 1
    return write


def expand(data, marks):
    size = len(data)
    data.extend(['_']*sum(marks))
    write = len(data)-1
    for read in range(size-1,-1,-1):
        data[write] = data[read]
        write -= 1
        if marks[read]:
            data[write] = '*'
            write -= 1
    return ''.join(data)


def contest(scores):
    best, lost = 0, -1
    for index in range(1,len(scores)):
        if scores[index] < scores[best]:
            lost = index
        else:
            best = index
    return best, lost


def ranks(schools, scores, count):
    seen = [0]*count
    result = [0]*len(scores)
    start = 0
    while start < len(scores):
        end = start+1
        while end < len(scores) and scores[end] == scores[start]:
            end += 1
        for pos in range(start,end):
            result[pos] = seen[schools[pos]]+1
        for pos in range(start,end):
            seen[schools[pos]] += 1
        start = end
    return result


def fixed(values, width):
    total = sum(values[:width])
    best, start = total, 0
    for right in range(width,len(values)):
        total += values[right]-values[right-width]
        if total > best:
            best = total
            start = right-width+1
    return start, best


def overload(times, amounts, limit):
    left = right = total = rounds = 0
    while right < len(times):
        rounds += 1
        if times[right]-times[left] < 60:
            total += amounts[right]
            if total > limit:
                return True, rounds
            right += 1
        else:
            total -= amounts[left]
            left += 1
    return False, rounds


def shortest(weights, goal):
    left = total = 0
    best = len(weights)+1
    for right in range(len(weights)):
        total += weights[right]
        while total >= goal:
            best = min(best,right-left+1)
            total -= weights[left]
            left += 1
    return best if best <= len(weights) else 0


def sums(values, queries):
    prefix = [0]
    for value in values:
        prefix.append(prefix[-1]+value)
    answers = []
    for left,right in queries:
        answers.append(prefix[right+1]-prefix[left])
    return answers


def occupancy(size, bookings):
    delta = [0]*(size+1)
    for start,end,amount in bookings:
        delta[start] += amount
        delta[end] -= amount
    used = 0
    result = []
    for slot in range(size):
        used += delta[slot]
        result.append(used)
    return result


def exact(values, target):
    freq = {0:1}
    current = answer = 0
    for value in values:
        current += value
        want = current-target
        answer += freq.get(want,0)
        freq[current] = freq.get(current,0)+1
    return answer


def fit(free, batches, capacity):
    bins = [[] for _ in range(capacity+1)]
    head = [0]*(capacity+1)
    for group,space in enumerate(free,1):
        if space:
            bins[space].append(group)
    groups = len(free)
    chosen = []
    for need in batches:
        size = need
        while size <= capacity and head[size] == len(bins[size]):
            size += 1
        if size > capacity:
            groups += 1
            group, size = groups, capacity
        else:
            group = bins[size][head[size]]
            head[size] += 1
        chosen.append(group)
        if size > need:
            bins[size-need].append(group)
    return chosen


def schedule(arrive, duration, level):
    lines = [[],[]]
    head = [0,0]
    incoming = clock = waiting = 0
    order = []
    while len(order) < len(arrive):
        if head[0] == len(lines[0]) and head[1] == len(lines[1]):
            clock = max(clock,arrive[incoming])
        while incoming < len(arrive) and arrive[incoming] <= clock:
            lines[level[incoming]].append(incoming)
            incoming += 1
        rank = 0 if head[0] < len(lines[0]) else 1
        job = lines[rank][head[rank]]
        head[rank] += 1
        order.append(job)
        waiting += clock-arrive[job]
        clock += duration[job]
    return order, waiting


def meetings(slots):
    available = 0
    chosen = []
    for start,end in slots:
        if start >= available:
            chosen.append((start,end))
            available = end
    return chosen


def distances(link):
    dist = [None]*len(link)
    for start in range(len(link)):
        path = []
        node = start
        while node != -1 and dist[node] is None:
            path.append(node)
            node = link[node]
        base = -1 if node == -1 else dist[node]
        while path:
            base += 1
            dist[path.pop()] = base
    return dist


def maxima(values, width):
    queue = [None]*len(values)
    head = tail = 0
    answer = []
    for right,value in enumerate(values):
        while head < tail and queue[head] <= right-width:
            head += 1
        while head < tail and values[queue[tail-1]] <= value:
            tail -= 1
        queue[tail] = right
        tail += 1
        if right+1 >= width:
            answer.append(values[queue[head]])
    return answer


def income(slots):
    best = [0]
    for index,(start,end,pay) in enumerate(slots):
        compatible = index
        while compatible > 0 and slots[compatible-1][1] > start:
            compatible -= 1
        skip = best[index]
        take = best[compatible]+pay
        best.append(max(skip,take))
    return best[-1]


ADVANCED = [
    (leaders, (([4,9,3,7],), ([4,9,9,9],3)), (([9,8,7,6],), ([9,9,9,9],3))),
    (pair, (([1,3,4,6,8,11,15],10), (2,3)), (([1,5,8],10), None)),
    (compact, (([4,-2,-3,7,0,5],), 4), (([-2,-3],), 0)),
    (expand, ((list('ABCD'),[0,1,0,1]), 'A*BC*D'), ((list('ABC'),[1,1,0]), '*A*BC')),
    (contest, (([9,1,2,8,10,11],), (5,3)), (([2,5,9,3,10,11],), (5,3))),
    (ranks, (([0,0,1,0,0],[98,95,95,95,90],2), [1,2,1,2,4]), (([1,1,1],[88,88,88],2), [1,1,1])),
    (fixed, (([3,1,5,2,6,1],3), (2,13)), (([-4,-1,-4,-1],2), (0,-5))),
    (overload, (([6,19,35,70,75],[1,13,3,2,7],20), (True,6)), (([0,60,120,180],[1,1,1,1],1), (False,7))),
    (shortest, (([2,3,1,2,4,3],7), 2), (([1,1,7],7), 1)),
    (sums, (([4,-2,7,1,-3],[(1,3),(0,0),(3,4)]), [6,4,-2]), (([5,-5,5],[(0,2),(1,1)]), [5,-5])),
    (occupancy, ((6,[(1,4,2),(3,6,1)]), [0,2,2,3,1,1]), ((4,[(0,2,1),(2,4,1)]), [1,1,1,1])),
    (exact, (([2,-2,2,0],2), 5), (([0,0],0), 3)),
    (fit, (([4,2,4,1],[3,1,2],4), [1,4,2]), (([1],[3,1],4), [2,1])),
    (schedule, (([0,1,4],[4,2,1],[1,1,0]), ([0,2,1],4)), (([0,1,5],[4,2,1],[1,1,0]), ([0,1,2],4))),
    (meetings, (([(1,3),(3,5),(0,7),(5,7)],), [(1,3),(3,5),(5,7)]), (([(0,4),(3,5),(4,8)],), [(0,4),(4,8)])),
    (distances, (([3,-1,0,1,2],), [2,0,3,1,4]), (([-1,0,1,2],), [0,1,2,3])),
    (maxima, (([5,2,4,4,1,3],3), [5,4,4,4]), (([9,7,6,8,2],3), [9,8,8])),
    (income, (([(0,2,4),(2,4,4),(0,4,11),(4,5,3)],), 14), (([(0,2,6),(2,4,6),(0,4,11),(4,5,3)],), 15)),
]
