"""Small, executable models for the eight exam papers and transfer exercises."""


def orders(stock, needs):
    done = 0
    for need in needs:
        if stock >= need:
            stock -= need
            done += 1
    return done, stock


def merge_times(a, b):
    i, j = len(a) - 1, len(b) - 1
    a.extend([0] * len(b))
    k = len(a) - 1
    rounds = 0
    while j >= 0:
        if i >= 0 and a[i] > b[j]:
            a[k] = a[i]
            i -= 1
        else:
            a[k] = b[j]
            j -= 1
        k -= 1
        rounds += 1
    return a, rounds


def inspect_jobs(data, m):
    queues = [[] for _ in range(m)]
    i = now = total = 0
    order = []
    while i < len(data) or any(queues):
        if i < len(data) and data[i][0] <= now:
            queues[data[i][2]].append(i)
            i += 1
        elif any(queues):
            k = 0
            while not queues[k]:
                k += 1
            p = queues[k].pop(0)
            total += now - data[p][0]
            now += data[p][1]
            order.append(p)
        else:
            now = data[i][0]
    return order, total


def erase(flags):
    i, j = 0, len(flags) - 1
    copies = 0
    while i <= j:
        if flags[i] == 'T':
            i += 1
        else:
            if flags[j] == 'T':
                flags[i] = flags[j]
                copies += 1
                i += 1
            j -= 1
    return i, copies


def deadline(cost, nxt):
    heads = [i for i in range(len(cost)) if i not in nxt]
    order = []
    days = 0
    for k in heads:
        span = 0
        while k != -1:
            order.append(k)
            span += cost[k]
            k = nxt[k]
        days = max(days, span)
    latest = [0] * len(cost)
    for k in reversed(order):
        end = days if nxt[k] == -1 else latest[nxt[k]] - 1
        latest[k] = end - cost[k] + 1
    return days, latest


def passes(left):
    n = len(left)
    rounds = checks = 0
    for i in range(n - 1):
        rounds += 1
        for j in range(n - 1, i, -1):
            checks += 1
            if left[j - 1] < left[j]:
                left[j - 1], left[j] = left[j], left[j - 1]
        if left[i] == 0:
            break
    return left, rounds, checks


def seat(m, sizes, last):
    bins = [[] for _ in range(m)]
    used = []
    for k in sizes:
        j = k
        while j < m and not bins[j]:
            j += 1
        if j == m:
            last += 1
            v = last
        else:
            v = bins[j].pop()
        used.append(v)
        bins[j - k].append(v)
    return used


def split_runs(data, pattern):
    h = i = 0
    m = len(pattern)
    segs = []
    while i + m <= len(data):
        if data[i:i + m] == pattern:
            if h < i:
                segs.append([0, h, i - 1])
            segs.append([m, i, i + m - 1])
            i += m
            h = i
        else:
            i += 1
    if h < len(data):
        segs.append([0, h, len(data) - 1])
    return segs


def expand(data, segs):
    for d, lo, hi in segs:
        if d:
            data.append(0)
    p = len(data) - 1
    for d, lo, hi in reversed(segs):
        for j in range(hi, lo - 1, -1):
            data[p] = data[j] + d
            p -= 1
        if d:
            data[p] = 127 + d
            p -= 1
    return data


def ranks(n, rows):
    r = [[0, 0, 201] for _ in range(n)]
    result = []
    for k, score in rows:
        r[k][1] += 1
        if score < r[k][2]:
            r[k][2] = score
            r[k][0] = r[k][1]
        result.append(r[k][0])
    return result


def finalists(scores, direct, reserve, target):
    p = q = 0
    count = len(direct)
    out = []
    while count < target and q < len(reserve):
        mark = scores[reserve[q]]
        while q < len(reserve) and scores[reserve[q]] == mark:
            while p < len(direct) and direct[p] < reserve[q]:
                out.append(direct[p])
                p += 1
            out.append(reserve[q])
            q += 1
            count += 1
    return out + direct[p:]


def visits(b):
    short = again = 0
    for i in range(0, len(b), 2):
        if b[i + 1][1] - b[i][1] < 5:
            short += 1
        if i > 0 and b[i][0] == b[i - 1][0]:
            if b[i][1] - b[i - 1][1] < 8:
                again += 1
    return short, again


def book_slots(requests, m):
    a = []
    ok = []
    for start, end in requests:
        flag = True
        p1 = 0
        while p1 < len(a) and a[p1][0] <= start:
            p1 += 1
        p2 = max(0, p1 - 1)
        while p2 < len(a) and a[p2][0] < end:
            if a[p2][1] == m:
                flag = False
                break
            p2 += 1
        if flag:
            for j in range(p1, p2):
                a[j][1] += 1
            a.insert(p2, [end, 0])
            a.insert(p1, [start, 1])
            if p1 > 0:
                a[p1][1] = a[p1 - 1][1] + 1
            a[p2 + 1][1] = a[p2][1] - 1
        ok.append(flag)
    return ok


def overload(reqs, m):
    i = j = s = rounds = 0
    while j < len(reqs):
        rounds += 1
        if reqs[j][0] - reqs[i][0] < 60:
            s += reqs[j][1]
            if s > m:
                return True, rounds
            j += 1
        else:
            s -= reqs[i][1]
            i += 1
    return False, rounds


def ship(lst, need):
    pre, p = 0, lst[0][2]
    bestpre = -1
    bestnum = None
    while p != -1 and bestnum != need:
        num = lst[p][1] - lst[p][0] + 1
        if num >= need and (bestnum is None or num < bestnum):
            bestpre, bestnum = pre, num
        pre, p = p, lst[p][2]
    if bestpre == -1:
        return []
    p = lst[bestpre][2]
    start = lst[p][0]
    if bestnum == need:
        lst[bestpre][2] = lst[p][2]
    else:
        lst[p][0] += need
    return [start, start + need - 1]


def move_group(rows, idx):
    held = rows[idx]
    k = idx
    while k < len(rows) - 1 and rows[k + 1][1] >= held[1]:
        rows[k] = rows[k + 1]
        k += 1
    rows[k] = held
    return rows


def recruit(reqs, skills, line):
    sel = [-1] * len(skills)
    while line:
        g = line.pop(0)
        best = -1
        gain = 0
        for i, known in enumerate(skills):
            if sel[i] == -1:
                count = sum(reqs[g][j] > 0 for j in known)
                if count > gain:
                    best, gain = i, count
        if best != -1:
            sel[best] = g
            for j in skills[best]:
                if reqs[g][j] > 0:
                    reqs[g][j] -= 1
            left = sum(reqs[g])
            if left:
                k = 0
                while k < len(line) and sum(reqs[line[k]]) >= left:
                    k += 1
                line.insert(k, g)
    return sel


def lab_seats(rows, requests):
    result = []
    for club, need in requests:
        p = -1
        for i in range(len(rows)):
            free = rows[i][2]
            if free >= need and (p == -1 or free < rows[p][2]):
                p = i
        if p == -1:
            continue
        first = rows[p][1]
        result.append([club, rows[p][0], first, first + need - 1])
        rows[p][1] += need
        rows[p][2] -= need
    return result


COMPREHENSIVE = [
    (orders,
     ((5,[4,2,3,1]), (2,0)),
     ((3,[4,2,2]), (1,1))),
    (merge_times,
     (([0,1,12],[2,4,11]), ([0,1,2,4,11,12],4)),
     (([3,5],[1]), ([1,3,5],3))),
    (inspect_jobs,
     (([[0,3,2],[1,1,2],[2,1,1],[4,3,0]],3), ([0,2,3,1],7)),
     (([[2,4,0],[3,1,0],[4,1,0],[12,1,0]],1), ([0,1,2,3],6))),
    (erase,
     ((list('TFFTF'),), (2,1)),
     ((list('FTT'),), (2,1))),
    (deadline,
     (([2,1,3,5,1,6],[-1,4,1,-1,-1,0]), (8,[7,7,4,4,8,1])),
     (([1,2,4],[-1,0,-1]), (4,[4,2,1]))),
    (passes,
     (([0,0,18,0,19,17],), ([19,18,17,0,0,0],4,14)),
     (([2,1,0],), ([2,1,0],2,3))),
    (seat,
     ((10,[7,6,3,3,1],0), [1,2,1,2,2]),
     ((10,[6,6,4,4],0), [1,2,2,1])),
    (split_runs,
     (([9,5,1,5,1,8],[5,1]), [[0,0,0],[2,1,2],[2,3,4],[0,5,5]]),
     (([1,1,1],[1,1]), [[2,0,1],[0,2,2]])),
    (expand,
     (([3,5,1,6],[[0,0,0],[2,1,2],[0,3,3]]), [3,129,7,3,6]),
     (([2,3,4],[[1,0,0],[2,1,2]]), [128,3,129,5,6])),
    (ranks,
     ((2,[(0,98),(1,96),(0,95),(1,95),(0,95),(0,90)]), [1,1,2,2,2,4]),
     ((1,[(0,200),(0,200),(0,199)]), [1,1,3])),
    (finalists,
     (([99,96,96,94],[0,3],[1,2],3), [0,1,2,3]),
     (([99,98,97,96],[1,3],[0,2],2), [1,3])),
    (visits,
     (([(1,480),(1,484),(1,491),(1,496),(2,497),(2,499)],), (2,1)),
     (([(1,10),(1,15),(1,23),(1,27)],), (1,0))),
    (book_slots,
     (([(10,20),(5,15),(12,18),(20,30)],1), [True,False,False,True]),
     (([(10,20),(12,25),(11,13),(20,22)],2), [True,True,False,True])),
    (overload,
     (([(6,1),(19,13),(35,3),(70,2),(75,7)],20), (True,6)),
     (([(0,1),(1,1),(2,1),(62,1)],4), (False,7))),
    (ship,
     (([[-1,-1,2],[206,208,-1],[201,204,1]],3), [206,208]),
     (([[-1,-1,2],[20,23,-1],[10,13,1]],3), [10,12])),
    (move_group,
     (([(0,5),(1,6),(4,8),(2,7),(3,4)],1), [(0,5),(4,8),(2,7),(1,6),(3,4)]),
     (([(0,3),(1,4),(2,3),(3,1)],0), [(1,4),(2,3),(0,3),(3,1)])),
    (recruit,
     (([[2,1,3],[0,3,1]],[[0,1],[1],[0,1,2],[1,2],[0,2],[2]],[0,1]), [1,1,0,1,0,0]),
     (([[1,1]],[[0]],[0]), [0])),
    (lab_seats,
     (([[2,11,5],[5,21,3],[7,31,5]],[[8,3],[4,4],[9,2],[6,1]]), [[8,5,21,23],[4,2,11,14],[9,7,31,32],[6,2,15,15]]),
     (([[4,6,3]],[[1,2],[2,3],[3,1]]), [[1,4,6,7],[3,4,8,8]])),
]

NOTES = {
    orders: {
        "if stock >= need:": "用恰好够的那一单检验等号。失败后库存原样留给下一单。",
        "stock -= need": "减的是件数，下一行加的是单数。",
    },
    merge_times: {
        "while j >= 0:": "乙表用完就停。此刻 k 应该等于 i。",
        "if i >= 0 and a[i] > b[j]:": "先排除甲已经读完的情况，再比较两个末项。",
    },
    inspect_jobs: {
        "if i < len(data) and data[i][0] <= now:": "把时钟这一刻刚到的也收进来。入队后时钟没有前进。",
        "total += now - data[p][0]": "趁 now 还是开测时刻，先算等待。",
    },
    erase: {
        "flags[i] = flags[j]": "左边有洞，右边有能保留的记录，这一刻才算一次搬动。",
        "j -= 1": "右端不管有没有拿来补洞，都已处理完。",
    },
    deadline: {
        "k = nxt[k]": "沿后继走，不按编号走。",
        "end = days if nxt[k] == -1 else latest[nxt[k]] - 1": "若有后继，本任务最后能用的是后继开工前一天。",
    },
    passes: {
        "rounds += 1": "先计一趟，再检查是否遇到零。",
        "checks += 1": "只要两项拿来比较就计一次，交换与否另算。",
    },
    seat: {
        "while j < m and not bins[j]:": "从刚好坐得下的桶出发，向右找第一张卡。",
        "bins[j - k].append(v)": "新建时 j 就等于容量。旧卡换桶前已经弹出。",
    },
    split_runs: {
        "if h < i:": "h 到 i 前一格属于尚未归段的旧数据。",
        "h = i": "刚跳过一整个匹配段，下一片空白从这里开始。",
    },
    expand: {
        "data[p] = data[j] + d": "d 为零也要搬数。p 决定写入位置，j 决定读谁。",
        "data[p] = 127 + d": "倒序写，所以标记最后落笔，成品中却排在本段最前。",
    },
    ranks: {
        "r[k][1] += 1": "同分也占人数，下一档名次才会跳。",
        "r[k][0] = r[k][1]": "分数下降时，此前见过的本校选手全都比当前人强。",
    },
    finalists: {
        "while count < target and q < len(reserve):": "只有打开下一档前才核对人数。",
        "while p < len(direct) and direct[p] < reserve[q]:": "把排在当前候补之前的直入者先输出，人数不再重复增加。",
    },
    visits: {
        "if b[i + 1][1] - b[i][1] < 5:": "往后一格量停留时间。",
        "if i > 0 and b[i][0] == b[i - 1][0]:": "往前一格量离开时间。先排除表头和不同学号。",
    },
    book_slots: {
        "p2 = max(0, p1 - 1)": "检查起点前最后一条记录，它决定起点处的占用。",
        "a.insert(p2, [end, 0])": "先插终点，后插起点会把它推到 p2 加一的位置。",
    },
    overload: {
        "s -= reqs[i][1]": "这张新单还没进来。只移走最老一单，下一轮再试。",
        "if s > m:": "数量恰好达到上限仍然合法。",
    },
    ship: {
        "bestpre, bestnum = pre, num": "把指向最佳段的那一行记下来，稍后才有办法删除。",
        "lst[bestpre][2] = lst[p][2]": "让前驱跳过刚好用完的段。",
    },
    move_group: {
        "rows[k] = rows[k + 1]": "右邻左移，洞向右走。被取出的整行保存在 held。",
        "rows[k] = held": "右边没有更大或相等的记录了，把整行放回。",
    },
    recruit: {
        "best = -1": "新一轮要重新选人，已录用的名单 sel 仍然有效。",
        "if count > gain:": "只有贡献严格更大才换人，同分先到者保留。",
    },
    lab_seats: {
        "if free >= need and (p == -1 or free < rows[p][2]):": "先确保坐得下，再看有没有更省空位的排。",
        "rows[p][1] += need": "名单先记旧座号。下一位从本次最后一座的后一格开始。",
    },
}
