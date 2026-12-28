"""Short explanations for decision points in the recorded examples."""
NOTES = {
    'leaders': {
        'if not record:': '第一人直接上擂台。此后每人只和上一轮冠军比一次。',
        'checks += 1': '不管冠军换不换，接下来这次比较都要算。'},
    'pair': {
        'left += 1': '最小数配最大的都不够，可以排除这个最小数。',
        'right -= 1': '最大数配最小的都超了，可以排除这个最大数。'},
    'compact': {
        'if values[read] >= 0:': 'read 逐格点名。即使跳过负数，write 也会守在原来的空位。',
        'values[write] = values[read]': '写入位置不会越过读位置，所以还没检查的原件是安全的。'},
    'expand': {
        'data[write] = data[read]': '先填成品里靠右的字母，再决定前面要不要补星。',
        'if marks[read]:': '查原下标的标记。write 已经移到刚写好的字母左边。'},
    'contest': {
        'lost = index': '挑战者输了。只覆盖最后的失败位置，擂主留任。',
        'best = index': '挑战者赢了。换擂主，先前记录的失利者不变。'},
    'ranks': {
        'result[pos] = seen[schools[pos]]+1': '同分者还没登记，查到的都是本校严格更高的人数。',
        'seen[schools[pos]] += 1': '本批名次已全部写好，现在才把他们计入下一批的竞争者。'},
    'fixed': {
        'total += values[right]-values[right-width]': '加上新右端，减去旧左端。两格相距一个窗口宽度。',
        'if total > best:': '相等就保留上一次的起点，从而选最早的一段。'},
    'overload': {
        'total -= amounts[left]': '只移走最老的一批。右边这批还在等，可能还要继续移走旧请求。',
        'if total > limit:': '新请求已经计入总量。恰好等于门槛还不算超额。'},
    'shortest': {
        'best = min(best,right-left+1)': '两端都在窗口内。先记合法长度，再尝试缩短。',
        'total -= weights[left]': '这个起点已经有过合法答案，以后再延长也不会更短。'},
    'sums': {
        'prefix = [0]': '在第一格前放一条累计线，方便从下标 0 开始查询。',
        'answers.append(prefix[right+1]-prefix[left])': '取右端之后的累计值，减去左端之前的累计值。'},
    'occupancy': {
        'delta[end] -= amount': '结束时刻已经不用设备，正好从这里撤销增加量。',
        'used += delta[slot]': '把变化量累加到上一时段的占用数，才得到真实占用。'},
    'exact': {
        'answer += freq.get(want,0)': '旧账出现几次，就有几个不同的起点。此刻还不能登记自己。',
        'freq[current] = freq.get(current,0)+1': '查完再登记，这一条只能给后面的终点使用。'},
    'fit': {
        'size += 1': '这个容量没有可用小组，再向大一格找。',
        'head[size] += 1': '旧桶的队首前进。旧格仍有数字，但这组已不在队中。',
        'bins[size-need].append(group)': '还有余位，按新容量转到另一个桶的队尾。'},
    'schedule': {
        'lines[level[incoming]].append(incoming)': '把设备空闲前和恰好同一时刻送达的器件全部登记。',
        'rank = 0 if head[0] < len(lines[0]) else 1': '到达事件处理完了。现在才看紧急队是否有人。',
        'waiting += clock-arrive[job]': '当前时钟是开始时刻，这次工作的处理时长还没加上去。'},
    'meetings': {
        'if start >= available:': '恰好接上也合法。若冲突，跳过这场，别动可用时刻。',
        'available = end': '只有真正接受的预约才会占用房间。'},
    'distances': {
        'base = -1 if node == -1 else dist[node]': '到终点标志就从 −1 起算。碰到已知地点就借用它的答案。',
        'dist[path.pop()] = base': '从后往前填。下一站的路程已知，本次多走一步。'},
    'maxima': {
        'head += 1': '队首的日期过期了。这里比较下标。',
        'tail -= 1': '新人至少一样大而且更晚过期。这里比较数值。',
        'answer.append(values[queue[head]])': '队首存的是下标，还要再读一次原表才得到数值。'},
    'income': {
        'compatible -= 1': '这场结束太晚，往前再找。允许结束与开始恰好重合。',
        'take = best[compatible]+pay': '只能接在兼容的前缀后面，不能直接加上全部旧请求的最优收入。'}
}


def explain(function, code, runs):
    name = function.__name__
    notes = NOTES[name]
    assert set(notes) <= {line.strip() for line in code}
    for run in runs:
        for step in run['frames']:
            line = code[step['line']].strip()
            note = notes.get(line)
            state = step['state']
            if name == 'overload' and line.startswith('if times['):
                times = state['times']
                first = int(times[int(state['left'])])
                last = int(times[int(state['right'])])
                action = '可以加入' if last-first < 60 else '要先移出最早一批'
                note = f'{last} − {first} = {last-first} 分钟，{action}。'
            if name == 'income' and line.startswith('best.append'):
                note = f"不接收入 {state['skip']}，接下收入 {state['take']}。选较大值填入下一格。"
            if note:
                step['note'] = note
