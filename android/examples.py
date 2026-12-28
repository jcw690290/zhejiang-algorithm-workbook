from advanced import ADVANCED
from comprehensive import COMPREHENSIVE


def winner(a):
    best, lost = 0, -1
    for i in range(1, len(a)):
        if a[i] < a[best]:
            lost = i
        else:
            best = i
    return best, lost


def pairs(n):
    seen = []
    for j in range(1, n-2):
        seen.append((j-1,j))
    return seen


def digit(s):
    i = len(s)-1
    while i >= 0:
        if '0' <= s[i] <= '9':
            return s[i]
        i -= 1
    return '*'


def skip(s,n):
    i, out = n, ''
    while i < len(s):
        out += s[i]
        i += 1
        if i % 5 == 0:
            i += n
    return out


def budget(s,t):
    out = ''
    for ch in s:
        if t < 0:
            break
        if ch == 'e':
            t -= 1
        else:
            out += ch
    return out


def peaks(a):
    for i in range(0,len(a)-1,2):
        if i > 0 and a[i] < a[i-1]:
            a[i],a[i-1] = a[i-1],a[i]
        if a[i] < a[i+1]:
            a[i],a[i+1] = a[i+1],a[i]
    return a


def frequent(a):
    run = best = 1
    pos = 0
    for i in range(1,len(a)):
        run = run+1 if a[i] == a[i-1] else 1
        if run > best:
            best, pos = run, i
    return a[pos]


def raise_one(a,pos):
    value = a[pos]+1
    i = pos
    while i+1 < len(a) and value > a[i+1]:
        a[i] = a[i+1]
        i += 1
    a[i] = value
    return a


def shift(a,pos,insert):
    if insert:
        a.append('_')
        for i in range(len(a)-1,pos,-1):
            a[i] = a[i-1]
        a[pos] = '*'
    else:
        for i in range(pos,len(a)-1):
            a[i] = a[i+1]
        a.pop()
    return ''.join(a)


def build(s,front):
    out = ''
    for ch in s[::2]:
        if front:
            out = ch + out
        else:
            out = out + ch
    return out


def possible(s,goal):
    left, right = 0, len(s)-1
    for ch in goal:
        if ch == s[left]:
            left += 1
        elif ch == s[right]:
            right -= 1
        else:
            return False
    return True


def visit(data,row):
    path = []
    while row != -1:
        path.append(data[row][0])
        row = data[row][1]
    return path


def bubble(a):
    for j in range(1,len(a)):
        if a[j] > a[j-1]:
            a[j],a[j-1] = a[j-1],a[j]
    return a


def passes(a):
    for end in range(len(a)-1,0,-1):
        for j in range(1,end+1):
            if a[j] > a[j-1]:
                a[j],a[j-1] = a[j-1],a[j]
    return a


def early(a):
    for end in range(len(a)-1,0,-1):
        changed = False
        for j in range(end):
            if a[j] > a[j+1]:
                a[j],a[j+1] = a[j+1],a[j]
                changed = True
        if not changed:
            break
    return a


def select_max(a):
    for start in range(len(a)-1):
        best = start
        for j in range(start+1,len(a)):
            if a[j] > a[best]:
                best = j
        a[start],a[best] = a[best],a[start]
    return a


def insert_sort(a):
    for end in range(1,len(a)):
        value = a[end]
        pos = end
        while pos > 0 and a[pos-1] > value:
            a[pos] = a[pos-1]
            pos -= 1
        a[pos] = value
    return a


def repair(a,pos,delta):
    value = a[pos]+delta
    while pos+1 < len(a) and a[pos+1] < value:
        a[pos] = a[pos+1]
        pos += 1
    a[pos] = value
    return a


def shell(a):
    for gap in (2,1):
        for i in range(gap,len(a)):
            j = i
            while j >= gap and a[j] < a[j-gap]:
                a[j],a[j-gap] = a[j-gap],a[j]
                j -= gap
    return a


def partition(a):
    i = 1
    for j in range(1,len(a)):
        if a[j] < a[0]:
            a[i],a[j] = a[j],a[i]
            i += 1
    a[0],a[i-1] = a[i-1],a[0]
    return a


def candidates(a):
    result = []
    for i in range(len(a)):
        value = a[i]
        if all(x < value for x in a[:i]) and all(x >= value for x in a[i+1:]):
            result.append(value)
    return result


def merge(a,b):
    i,j = 0,0
    out = []
    while i < len(a) and j < len(b):
        if a[i] <= b[j]:
            out.append(a[i])
            i += 1
        else:
            out.append(b[j])
            j += 1
    return out+a[i:]+b[j:]


def counting(a):
    count = [0]*5
    for value in a:
        count[value] += 1
    out = []
    for value in range(5):
        out += [value]*count[value]
    return out


def choose(space,need):
    buckets = [[],[],[],[]]
    for group,free in enumerate(space,1):
        buckets[free].append(group)
    for free in range(need,4):
        if buckets[free]:
            return buckets[free][0]
    return -1


def stable(rows,equal):
    out = []
    for item in rows:
        pos = len(out)
        while pos > 0 and (out[pos-1][0] > item[0] or (equal and out[pos-1][0] == item[0])):
            pos -= 1
        out.insert(pos,item)
    return out


def rerank(needs,drop):
    order = list(range(len(needs)))
    needs[0] -= drop
    i = 0
    while i+1 < len(order):
        other = order[i+1]
        if (-needs[0],0) <= (-needs[other],other):
            break
        order[i] = other
        i += 1
    order[i] = 0
    return order


def books(ops):
    stack = []
    out = ''
    for op in ops:
        if op != '#':
            stack.append(op)
        elif stack:
            out += stack.pop()
    return out


def pointer(ops):
    data = ['_']*3
    top = -1
    for op in ops:
        if op == '#' and top >= 0:
            top -= 1
        elif op != '#' and top < 2:
            top += 1
            data[top] = op
    return data[:top+1]


def slots(data,ops):
    stack = []
    for i,op in enumerate(ops):
        if op and data[i] != '#':
            stack.append(data[i])
            data[i] = '#'
        elif not op and data[i] == '#' and stack:
            data[i] = stack.pop()
    return ''.join(data)


def legal(goal):
    stack = []
    pos = 0
    for ch in 'ABC':
        stack.append(ch)
        while stack and stack[-1] == goal[pos]:
            stack.pop()
            pos += 1
    return pos == len(goal)


def match(s):
    stack = []
    for ch in s:
        if ch in '([':
            stack.append(ch)
        elif not stack or stack.pop()+ch not in ('()','[]'):
            return False
    return not stack


def clean(values):
    stack = []
    for value in values:
        while stack and stack[-1] < value:
            stack.pop()
        stack.append(value)
    return stack


def transfer(left,right):
    if not right:
        while left:
            right.append(left.pop())
    return right.pop()


def dual(a,b):
    total = 0
    while a:
        while b and a[-1] > b[-1]:
            if (a[-1]+b[-1]) % 2:
                a.append(b[-1])
            b.pop()
        if b:
            b.pop()
        total += a.pop()
    return total


def serve(ops):
    line = []
    out = ''
    for op in ops:
        if op != '#':
            line.append(op)
        elif line:
            out += line.pop(0)
    return out


def linear(ops):
    data = ['_']*len(ops)
    head = tail = 0
    for ch in ops:
        if ch != '#':
            data[tail] = ch
            tail += 1
        elif head < tail:
            head += 1
    return ''.join(data[head:tail])


def rotate(q):
    head = 0
    out = ''
    while head < len(q):
        if head % 3 == 0:
            out += q[head]
        else:
            q.append(q[head])
        head += 1
    return out


def reuse(extra):
    data = list('ABCD')
    tail = 0
    for ch in extra:
        data[tail] = ch
        tail = (tail+1)%4
    return ''.join(data[2:]+data[:tail])


def ring(head,tail):
    count = (tail-head+5)%5
    used = []
    for offset in range(count):
        used.append((head+offset)%5)
    return used


def reserve(s):
    data = ['_']*5
    head = tail = 3
    for ch in s:
        if (tail+1)%5 == head:
            break
        data[tail] = ch
        tail = (tail+1)%5
    return tail


def full(ops):
    data = ['_']*3
    head = tail = count = 0
    for ch in ops:
        if ch == '#' and count:
            head = (head+1)%3
            count -= 1
        elif ch != '#' and count < 3:
            data[tail] = ch
            tail = (tail+1)%3
            count += 1
    return count


def recent(values):
    data = [0]*5
    head,tail,total = 0,4,0
    for value in values:
        data[tail] = value
        total += data[tail]-data[head]
        head = (head+1)%5
        tail = (tail+1)%5
    return total


def priority(high,normal):
    out = ''
    while high or normal:
        if high:
            out += high.pop(0)
        else:
            out += normal.pop(0)
    return out


def move(need):
    lines = [[],[2],[1,3]]
    group = lines[2].pop(0)
    free = 2-need
    if free > 0:
        lines[free].append(group)
    return lines


def total(n):
    if n <= 1:
        return n
    small = total(n-1)
    return small+n


def steps(n):
    if n <= 0:
        return 0
    return 1+steps(n-2)


def meet(a,s):
    if a >= s:
        return a
    return meet(a+1,s-a)


def letters(s,pos):
    if pos >= len(s)-2:
        return s[pos]
    inside = letters(s,pos+2)
    return inside+s[pos]


def digits(n):
    if n < 10:
        return n
    digit = n%10
    rest = digits(n//10)
    return rest+digit


def fib(n):
    if n < 2:
        return n
    left = fib(n-1)
    right = fib(n-2)
    return left+right


def count_calls(n):
    if n < 3:
        return n,1
    a,x = count_calls(n-1)
    b,y = count_calls(n-3)
    return a+b,1+x+y


def depth(n):
    if n < 3:
        return 1
    left = depth(n-1)
    right = depth(n-3)
    return 1+max(left,right)


def repeat(a,s):
    while a < s:
        a,s = a+1,s-a
    return a


def unwind(s):
    pending = []
    for pos in range(0,len(s),2):
        pending.append(s[pos])
    out = ''
    while pending:
        out += pending.pop()
    return out


EXAMPLES = {
    'advanced': ADVANCED,
    'comprehensive': COMPREHENSIVE,
    'arrays': [
        (winner, (([4,9,3,7],), (1,3)), (([4,3,9],), (2,1))),
        (pairs, ((8,), [(0,1),(1,2),(2,3),(3,4),(4,5)]), ((3,), [])),
        (digit, (('172D6AF',), '6'), (('ABC',), '*')),
        (skip, (('abcdefghi',2), 'cdehi'), (('abcdefghi',1), 'bcdeghi')),
        (budget, (('keeper',2), 'kp'), (('keeper',1), 'k')),
        (peaks, (([9,8,2,5],), [9,2,8,5]), (([1,4,2,9],), [4,1,9,2])),
        (frequent, (([2,2,4,4,4],), 4), (([2,2,4,4],), 2)),
        (raise_one, (([2,2,2,5],0), [2,2,3,5]), (([2,5],1), [2,6])),
        (shift, ((list('ABC'),1,True), 'A*BC'), ((list('ABCD'),1,False), 'ACD')),
        (build, (('abcdef',True), 'eca'), (('abcdef',False), 'ace')),
        (possible, (('abcde','aecbd'), False), (('abcde','aedbc'), True)),
        (visit, (([[11,3],[23,-1],[15,0],[26,1]],0), [11,26,23]), (([[11,3],[23,-1],[15,0],[26,1]],2), [15,11,26,23])),
    ],
    'sorting': [
        (bubble, (([2,3,8],), [3,8,2]), (([8,3,2],), [8,3,2])),
        (passes, (([3,1,4,2],), [4,3,2,1]), (([1,2],), [2,1])),
        (early, (([2,3,1,4],), [1,2,3,4]), (([1,2,3,4],), [1,2,3,4])),
        (select_max, (([2,7,9,4],), [9,7,4,2]), (([8,1,6],), [8,6,1])),
        (insert_sort, (([2,5,8,4],), [2,4,5,8]), (([2,5,8,1],), [1,2,5,8])),
        (repair, (([1,1,1,4],0,1), [1,1,2,4]), (([1,2,3,4],0,5), [2,3,4,6])),
        (shell, (([8,1,4,3],), [1,3,4,8]), (([2,1,4,3],), [1,2,3,4])),
        (partition, (([5,7,2,4],), [4,2,5,7]), (([2,7,5,4],), [2,7,5,4])),
        (candidates, (([2,4,3,5,6,9,7],), [2,5,6]), (([8,2,4,6,9],), [9])),
        (merge, (([1,5],[2,3,7]), [1,2,3,5,7]), (([],[2,3]), [2,3])),
        (counting, (([3,1,3,0],), [0,1,3,3]), (([4,4],), [4,4])),
        (choose, (([2,1,2],2), 1), (([2,1,2],3), -1)),
        (stable, ((['9A','9B','8C'],False), ['8C','9A','9B']), ((['9A','9B','8C'],True), ['8C','9B','9A'])),
        (rerank, (([6,5,4],2), [1,0,2]), (([6,5,4],3), [1,2,0])),
    ],
    'stack': [
        (books, (('AB#C#',), 'BC'), (('ABC###',), 'CBA')),
        (pointer, (('AB#',), ['A']), (('AB#C',), ['A','C'])),
        (slots, ((list('AB##'),[1,1,0,0]), '##BA'), ((list('AB##'),[0,1,0,0]), 'A#B#')),
        (legal, (('CAB',), False), (('BAC',), True)),
        (match, (('([)]',), False), (('([])',), True)),
        (clean, (([8,5,3,6],), [8,6]), (([8,5,3,5],), [8,5,5])),
        (transfer, ((list('ABC'),[] ), 'A'), ((list('BC'),['A']), 'A')),
        (dual, (([6],[2,7,2,1,5]), 15), (([6],[4]), 6)),
    ],
    'queue': [
        (serve, (('AB#C#',), 'AB'), (('#ABC###',), 'ABC')),
        (linear, (('AB#C',), 'BC'), (('AB##',), '')),
        (rotate, ((list('print'),), 'pnitr'), ((list('AB'),), 'AB')),
        (reuse, (('E',), 'CDE'), (('EF',), 'CDEF')),
        (ring, ((3,1), [3,4,0]), ((2,2), [])),
        (reserve, (('ABCDE',), 2), (('AB',), 0)),
        (full, (('ABC#D',), 3), (('ABC###',), 0)),
        (recent, (([1,2,3,4,5],), 14), (([1,2,3],), 6)),
        (priority, ((list('CD'),list('AB')), 'CDAB'), (([],list('AB')), 'AB')),
        (move, ((1,), [[],[2,1],[3]]), ((2,), [[],[2],[3]])),
    ],
    'recursion': [
        (total, ((4,), 10), ((1,), 1)),
        (steps, ((5,), 3), ((4,), 2)),
        (meet, ((6,21), 8), ((6,22), 9)),
        (letters, (('abcde',0), 'eca'), (('abcdef',0), 'eca')),
        (digits, ((482,), 14), ((405,), 9)),
        (fib, ((4,), 3), ((3,), 2)),
        (count_calls, ((5,), (5,7)), ((3,), (2,3))),
        (depth, ((5,), 4), ((3,), 2)),
        (repeat, ((6,22), 9), ((8,8), 8)),
        (unwind, (('abcde',), 'eca'), (('x',), 'x')),
    ],
}
