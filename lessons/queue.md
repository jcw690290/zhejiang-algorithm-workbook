# 队列与循环队列

## 01 排队时，谁先来谁先走

A、B、C 依次走进食堂，先到窗口的一定是 A。把列表左边当出口，右边当入口。井号来一次就服务一人，空队遇到井号就跳过。

AB#C# 的第二次服务，B 虽然已经等了一会儿，仍排在 C 前。和栈的例子对照，只改取出的位置就能改变结果。这里为了直观看顺序使用 pop(0)，长队反复搬动数据会很慢。

```python
def serve(ops):
    line = []
    out = ''
    for op in ops:
        if op != '#':
            line.append(op)
        elif line:
            out += line.pop(0)
    return out

print(serve('AB#C#'))
print(serve('#ABC###'))
```

### 动手推演

比较同样输入放进栈会输出什么。

### 随堂练习

AB## 的服务顺序？

- A. BA
- B. AB
- C. AA

**答案 B**。第一位 A 先走，随后才到 B。

### 真题入口

- 202306-Q11 原题有些人不离开，找出他们回到队尾的代码。

## 02 队首指向人，队尾指向空位

head 是下一位要服务的人，tail 是下一位新人要写入的位置。初始两个都是 0。写入 A 后 tail 才变成 1，区间 [0,1) 只有一人。

服务时只需把 head 加一，旧格不必擦。在线性队列中，有效人数是 tail−head。若题目把 tail 指向最后一个人，这个公式就得调整。先看它是先写还是先加。

```python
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

print(linear('AB#C'))
print(linear('AB##'))
```

### 动手推演

在 head 变化后找出还留在数组里却已失效的字母。

### 随堂练习

head=2，tail=5，下一位新人写到哪格？

- A. 2
- B. 4
- C. 5

**答案 C**。第 4 格是最后一名已有成员，第 5 格才空。

### 真题入口

- 202306-Q11 根据初始的 0 和 5，圈出五个字母所在的区间。

## 03 出队后又排回去，队长变了吗

读队首 p 时 head 为 0，可以被 3 整除，输出。下一个 r 的下标是 1，写到末尾再让 head 前进。r 暂时离开队首，又成为队尾。

回队时入口和出口各前进一步，人数不变。真正输出时只有出口前进，人数减一。head 统计处理过几次，不能用已经输出的字符数代替它。

```python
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

print(rotate(list('print')))
print(rotate(list('AB')))
```

### 动手推演

列出 head 为 0、3、6、9、12 时读到的字母。

### 随堂练习

初始 ABC，第二次输出谁？

- A. B
- B. C
- C. A

**答案 A**。先输出 A，B、C 各回一次队，随后轮到 B。

### 真题入口

- 202306-Q11 把 len(q) 换回 tail，核对最后一位的下标。

## 04 假溢出，为什么前面空着还写不了

四个位置都写过，A、B 已经离开，队里只有 C、D。线性写指针到了 4，继续写会越界。真正缺的是一条回到 0 的路。

把下一格写成 (位置+1)%容量。对四格而言，3 的下一格是 0。新来的 E 可以放在 A 的旧位置。此时直接从左向右读数组会误以为 E 排在 C 前。

```python
def reuse(extra):
    data = list('ABCD')
    tail = 0
    for ch in extra:
        data[tail] = ch
        tail = (tail+1)%4
    return ''.join(data[2:]+data[:tail])

print(reuse('E'))
print(reuse('EF'))
```

### 动手推演

约定恰好离开两人，最多补两人。比较物理顺序和服务顺序。

### 随堂练习

补入 E 后队首是谁？

- A. E
- B. D
- C. C

**答案 C**。head 仍在 2，入口回绕不改变队首。

### 真题入口

- 202501-Q12 顺着取余表达式画出最后一格回到 0 的箭头。

## 05 环形队列，跨过零点怎么算人数

五格队列，head 在 3，tail 在 1，尾指针指空位。沿 3、4、0 走过去，数出三人。直接相减得到 −2，加上一圈 5 正好为 3。

统一写成 (tail−head+size)%size。没跨界时多加的一圈会被取余去掉。这里约定留一格不用，因此两指针相等只表示空。若允许占满，这两个位置单独就分不清了。

```python
def ring(head,tail):
    count = (tail-head+5)%5
    used = []
    for offset in range(count):
        used.append((head+offset)%5)
    return used

print(ring(3,1))
print(ring(2,2))
```

### 动手推演

先按公式算人数，再逐个点名，看看尾指针所在格有没有被读。

### 随堂练习

五格中 head=4，tail=2，占几格？

- A. 2
- B. 3
- C. 4

**答案 B**。依次是 4、0、1，到 2 就停。

### 真题入口

- 202501-Q12 h、t 同时前进时，它们之间的环形距离变不变？

## 06 留一格判满，为什么要少坐一个人

五格全放满，入口绕回出口，指针状态和空队一样。干脆约定入口再往前一步就要撞上出口时停止接人。五格最多存四人，始终留一格。

判满检查的是入口的下一格。若先写再判，最后一个空位已经被占用。判空则直接看两个指针是否相等。两条规则共享同一个指针约定。

```python
def reserve(s):
    data = ['_']*5
    head = tail = 3
    for ch in s:
        if (tail+1)%5 == head:
            break
        data[tail] = ch
        tail = (tail+1)%5
    return tail

print(reserve('ABCDE'))
print(reserve('AB'))
```

### 动手推演

从 3 起步，看看 E 为什么进不去。

### 随堂练习

五格留一，head=1，满时 tail 是多少？

- A. 0
- B. 1
- C. 4

**答案 A**。0 的下一格是 1，此时四个有效位置为 1 到 4。

### 真题入口

- 202501-Q12 原题每轮固定读写，检查它是否真的包含判满分支。

## 07 另记人数，五个格子都能用

如果多记一个 count，空和满就有了不同证据。两指针相等时，count 为 0 表示无人，等于容量表示全满。每次成功进队加一，成功出队减一。

用三格演示最容易看清。ABC 入队后 tail 绕回 0，A 离开后 head 到 1，D 补到 0。有效顺序是 B、C、D，虽然 D 在数组最左边。

```python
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

print(full('ABC#D'))
print(full('ABC###'))
```

### 动手推演

比较结束时两个指针是否相等，哪一个量能区分状态？

### 随堂练习

满队再请求入队，程序怎样处理？

- A. 覆盖队首
- B. 忽略请求
- C. 人数加一

**答案 B**。count 小于容量才允许写入。

### 真题入口

- 202306-Q11 线性队列可以直接比较大小，换成环形后为什么不行？

## 08 五格保存最近四项的和

最近四天卖出 1、2、3、4 件，合计 10。第五天卖 5 件，新的四天是 2、3、4、5。旧总和加 5 再减 1，得到 14。每次只需照顾进来和离开的两项。

五格里用四格保存旧窗口，另一格接收新人。写入和删去的位置分开，旧值就不会提前消失。最初缺的日子用 0 补齐。每轮完成后两个指针一起向前。

```python
def recent(values):
    data = [0]*5
    head,tail,total = 0,4,0
    for value in values:
        data[tail] = value
        total += data[tail]-data[head]
        head = (head+1)%5
        tail = (tail+1)%5
    return total

print(recent([1,2,3,4,5]))
print(recent([1,2,3]))
```

### 动手推演

找出第几轮第一次减掉非零值。

### 随堂练习

输入 2、2、2、2、9，最后总和？

- A. 17
- B. 13
- C. 15

**答案 C**。加 9 时要减掉最早的 2，留下三个 2 和一个 9。

### 真题入口

- 202501-Q12 qa 保存单项，qb 保存和。打印时两个下标各指向哪一轮？

## 09 优先级队列，先选通道再选人

普通队有 A、B，紧急队有 C。设备空闲先看紧急队，有人就取 C。之后才轮到 A、B。优先级决定先挑哪条队，进入同一条队的人仍保持到达顺序。

这里所有人都已到达，0 代表最高级。若题目还给了到达时间，没到的人不能提前参与挑选。两队都空时也不能硬读队首。

```python
def priority(high,normal):
    out = ''
    while high or normal:
        if high:
            out += high.pop(0)
        else:
            out += normal.pop(0)
    return out

print(priority(list('CD'),list('AB')))
print(priority([],list('AB')))
```

### 动手推演

观察第一条队清空之后，条件如何改变服务对象。

### 随堂练习

紧急队 BA，普通队 C，谁先处理？

- A. B
- B. A
- C. C

**答案 A**。先取最高优先级队首，同队不按字母排序。

### 真题入口

- 202301-Q15 若送达与设备空闲同时发生，先入队还是先选人？

## 10 多个队列，桶里应该放什么

三个小组按建立顺序编号。第 1、3 组都空两位，第 2 组空一位。给每个余量开一条队，队里放组号。来了两人，先从空两位的队首取 1 组。

若只安排一人进入还空两位的小组，组号就要从原队离开，重新进入空一位的队尾。原来的 2 组比它更早到新队，所以排在它前面。示例指定从空两位的队伍取组。

```python
def move(need):
    lines = [[],[2],[1,3]]
    group = lines[2].pop(0)
    free = 2-need
    if free > 0:
        lines[free].append(group)
    return lines

print(move(1))
print(move(2))
```

### 动手推演

观察 1 组的去处。满组为什么不再参加分配？

### 随堂练习

安排一人后，空一位的队首是谁？

- A. 1 组
- B. 2 组
- C. 3 组

**答案 B**。新来的 1 组接在原有 2 组后面。

### 真题入口

- 202401-Q15 画出组号随空位变化在各队之间的移动。
