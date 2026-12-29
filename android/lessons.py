"""Compile the readable chapter and its four-card demonstrations."""
from pathlib import Path
import re
from walkthrough import walkthrough, EXAMPLES

SOURCE = Path(__file__).resolve().parents[1] / 'lessons' / 'linked-list.md'

# A frame holds the entry card, the four outgoing links, the highlighted card
# and an observation. For multi-list examples only the indicated entry is traced.
def demo(number):
    values = ['7','5','3','9']
    base = [3,-1,0,-1]
    frames = []
    def step(note, focus, head=2, links=None):
        edges = list(base if links is None else links)
        assert len(edges)==4 and all(-1<=p<4 for p in edges+[head,focus])
        frames.append(dict(head=head, links=edges, focus=focus, note=note))
    if number == 1:
        step('从入口 2 出发。先报出 3，再找 0 号卡。',2)
        step('head = 0。现在直接从学号 7 开始。',0,0)
        step('head = 1。学号 5 自己就能排成一队。',1,1)
    elif number == 2:
        step('p = head = 2。手指放在学号 3 上。',2)
        step('p = nxt[2] = 0。手指移到了学号 7，路线没变。',0)
        step('nxt[p] = 1。改的是 0 号卡。现在 7 后面是 5。',0,2,[1,-1,0,-1])
    elif number == 3:
        step('p = 2，还没有输出。',2)
        step('报出 3，再令 p = 0。下标 0 仍然有效。',0)
        step('报出 7，再令 p = 3。',3)
        step('报出 9，p 变成 -1。再次判断时退出循环。',-1)
    elif number == 4:
        step('把 1 号卡插到最前。先记住旧入口 2。',1)
        step('nxt[1] = 2。新卡已经接好，还没换入口。',1,2,[3,2,0,-1])
        step('head = 1。现在从学号 5 开始。',1,1,[3,2,0,-1])
    elif number in (5,7):
        if number==7:
            step('pre = -1，p = 2。3 < 5，可以越过。',2)
            step('pre = 2，p = 0。7 < 5 不成立，停在这里。',0)
        else:
            step('在 2 后面插入 1。要保住原来通往 0 的路。',2)
        step('nxt[1] = 0。先让 5 指向 7。',1,2,[3,0,0,-1])
        step('nxt[2] = 1。现在 3 后面是 5，5 后面是 7。',2,2,[3,0,1,-1])
    elif number == 6:
        values = ['-7','-5','3','9']
        base = [3,0,1,-1]
        step('p = 2。保留 3，pre 记住 2。',2)
        step('p = 1。删 -5，写 nxt[2] = 0。pre 仍是 2。',1,2,[3,0,0,-1])
        step('p = 0。删 -7，写 nxt[2] = 3。pre 仍是 2。',0,2,[3,0,3,-1])
        step('p = 3。保留 9，pre 变成 3。下一步到 -1。',3,2,[3,0,3,-1])
    elif number == 8:
        values = ['7','-5','3','-9']
        step('新队为空。旧链从 2 开始，先读 3。',2,-1,[3,0,1,-1])
        step('q = 1。首个节点 2 同时是新队首与队尾。',2,2,[3,0,-1,-1])
        step('q = 0。把 -5 接到最前，尾仍是 2。',1,1,[3,2,-1,-1])
        step('q = 3。把 7 接到最后，尾变为 0。',0,1,[-1,2,0,-1])
        step('q = -1。把 -9 接到最前，结束。',3,3,[-1,2,0,1])
    elif number == 9:
        step('2 加入 0 队，队首和队尾都是 2。',2,2,[-1]*4)
        step('1 加入 1 队。当前仍从 0 队入口观察。',1,2,[-1]*4)
        step('0 加入 0 队。把 2 的出口接到 0。',0,2,[-1,-1,0,-1])
        step('3 加入 1 队。把 1 接到 3。两队队尾分别为 0、3。',3,2,[-1,3,0,-1])
        step('换到 1 队入口。文件 5 在前，文件 9 在后。',1,1,[-1,3,0,-1])
    elif number == 10:
        values = ['哨兵','20–21','10–13','30–32']
        base = [2,3,1,-1]
        step('入口指向哨兵。第一段由 nxt[0] 找到。',0,0)
        step('长度 4，够用。暂时记 bestpre = 0。',2,0)
        step('长度 2，不够。保留上次的选择。',1,0)
        step('长度 3，恰好够。改记 bestpre = 1。',3,0)
        step('取光最后一段，把 1 接到 -1。',1,0,[2,-1,1,-1])
    else:
        assert number==11
        step('正向访问 2。total = 3，order = [2]。',2)
        step('正向访问 0。total = 10，order = [2, 0]。',0)
        step('正向访问 3。total = 19，order = [2, 0, 3]。',3)
        step('倒着读 order。3 是尾节点，dist[3] = 0。',3)
        step('0 的后继是 3，dist[0] = 1 + 0 = 1。',0)
        step('2 的后继是 0，dist[2] = 1 + 1 = 2。',2)
    return dict(values=values, frames=frames)

def chapter(questions,course='linked-list'):
    source = SOURCE.with_name(course+'.md')
    count = len(EXAMPLES[course]) if course in EXAMPLES else {'linked-list':11,'search':13,'search-tree':10}[course]
    topic = '链表' if course=='linked-list' else '二分查找'
    linked = {q['id'] for q in questions if topic in q['topics']}
    if course=='search-tree':
        linked &= {'202401-Q10','202406-Q10'}
    if course=='advanced':
        linked = {q['id'] for q in questions if q['id'] in {
            '202301-Q15','202306-Q15','202401-Q11','202401-Q15','202406-Q15',
            '202501-Q12','202501-Q15','202506-Q11','202506-Q15','202601-Q15','202606-Q11'}}
    elif course=='comprehensive':
        linked = {q['id'] for q in questions if q['number']==15}
    elif course in EXAMPLES:
        tags = {'arrays':{'数组基本操作与遍历','字符串处理'}, 'sorting':{'排序优化与应用','插入排序','计数排序和桶排序','擂台法'},
                'queue':{'队列与循环队列'}, 'stack':{'栈'}, 'recursion':{'迭代与递归'}}
        linked = {q['id'] for q in questions if tags[course].intersection(q['topics'])}
        if course=='sorting':
            linked.discard('202601-Q15')
            linked.add('202301-Q15')
    return parse_lessons(source, course, linked, count)


def parse_lessons(source, course, linked, count=None):
    lessons = []
    for number,part in enumerate(re.split(r'^## ',source.read_text(encoding='utf8'),flags=re.M)[1:],1):
        line,body = part.split('\n',1)
        assert line.startswith(f'{number:02} ')
        reading,rest = body.split('### 动手推演')
        task,rest = rest.split('### 随堂练习')
        quiz,links = rest.split('### 真题入口')
        prompt,answer = quiz.split('**答案 ')
        question,*choices = prompt.strip().split('\n- ')
        assert len(choices)==3 and answer[0] in 'ABC'
        assert all(c.startswith(k+'. ') for c,k in zip(choices,'ABC'))
        refs = dict(re.findall(r'^- (\d{6}-Q\d+) (.+)$',links,re.M))
        assert refs and set(refs)<=linked
        lessons.append(dict(title=line[3:],reading=reading.strip(),task=task.strip(),
            question=question.strip(),choices=choices,correct='ABC'.index(answer[0]),
            why=answer.split('**。',1)[1].strip(),refs=refs,**(demo(number) if course=='linked-list' else {})))
        if course in EXAMPLES:
            lessons[-1].update(walkthrough(course,number-1,reading))
    assert lessons and (count is None or len(lessons)==count), source
    return lessons
