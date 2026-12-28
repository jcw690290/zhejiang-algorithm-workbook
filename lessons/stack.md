# 栈

## 01 最后放进去的为什么最先出来

桌上叠三本书，依次放 A、B、C。要拿 B 得先挪开 C。代码把列表右端当作最上面，append 往上放，pop 从上拿走并返回这本书。

用井号代表拿一次。AB#C# 里第一次拿走 B，接着放 C，再拿走 C。A 一直压在最下面。只有全部放完再全部取走，输出才一定是完整的倒序。

```python
def books(ops):
    stack = []
    out = ''
    for op in ops:
        if op != '#':
            stack.append(op)
        elif stack:
            out += stack.pop()
    return out

print(books('AB#C#'))
print(books('ABC###'))
```

### 动手推演

读完第二个井号时，栈底还剩谁？

### 随堂练习

输入 A#BC##，输出？

- A. ACB
- B. CBA
- C. ABC

**答案 A**。A 立刻取走，随后 C 压在 B 上。

### 真题入口

- 202301-Q12 把成功入栈的字母按先后写在纸上，每次只划掉最上面一个。

## 02 top 指的是书还是空位

用固定三格存书。这里 top 指向最后一本，空时设 −1。放书先加一再写，第一本落在 0。取书先读再减一。有效本数始终是 top+1。

若另一份程序用 top 指下一个空位，空时就是 0，入栈先写再加一。辨认约定最快的办法是模拟第一本。别在空栈直接读 −1，Python 会读到数组尾格。

```python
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

print(pointer('AB#'))
print(pointer('AB#C'))
```

### 动手推演

出栈后看 B 是否还留在物理格里，再看 C 写到哪里。

### 随堂练习

top 为 1，有效元素几个？

- A. 1
- B. 2
- C. 3

**答案 B**。下标 0 和 1 都有效，旧数据不一定已清空。

### 真题入口

- 202601-Q11 数清 stka 初始有效元素，排除末尾的备用格。

## 03 随机操作也有门槛

随机数为 1 只代表想入栈，还得看当前位置有没有字母。随机数为 0 想出栈，要求面前是空位而且栈里有东西。三项条件缺一，原位置就保持原样。

把字母移进栈后，原格要改成井号。拿出来时再填到当前空格。数一数表内和栈内的字母总数，整个过程都应该守恒。

```python
def slots(data,ops):
    stack = []
    for i,op in enumerate(ops):
        if op and data[i] != '#':
            stack.append(data[i])
            data[i] = '#'
        elif not op and data[i] == '#' and stack:
            data[i] = stack.pop()
    return ''.join(data)

print(slots(list('AB##'),[1,1,0,0]))
print(slots(list('AB##'),[0,1,0,0]))
```

### 动手推演

第二组第一次想出栈时有哪些条件没满足？

### 随堂练习

AB## 的四次操作全为 0，最终表？

- A. ##BA
- B. ABBA
- C. AB##

**答案 C**。栈一直空着，没有可拿出的字母。

### 真题入口

- 202301-Q12 找到每个字母离开原格后最早可能出现的位置。

## 04 能不能按这个次序出栈

A、B、C 按顺序来，想先拿 C，就必须把 A 和 B 都压进去。取走 C 后 B 挡在 A 上面，下一位不可能是 A。所以 CAB 无法实现。

验证时每到一个新字母就压栈。只要栈顶等于下一个想要的字母，就立刻取走。若压入更多字母，只会挡住当前要取的那个。这里约定输入字母互异，目标是它们的一个排列。

```python
def legal(goal):
    stack = []
    pos = 0
    for ch in 'ABC':
        stack.append(ch)
        while stack and stack[-1] == goal[pos]:
            stack.pop()
            pos += 1
    return pos == len(goal)

print(legal('CAB'))
print(legal('BAC'))
```

### 动手推演

在 C 刚出栈时暂停，谁挡住了 A？

### 随堂练习

哪个序列能实现？

- A. BCA
- B. CAB
- C. 两者都不能

**答案 A**。压 A、B 后取 B，再压 C，依次取 C、A。

### 真题入口

- 202301-Q12 先用后进先出排除不合法路线，再检查原表有没有足够空位。

## 05 括号配对，数量对了还差什么

左括号像还没合上的盒子。最近打开的盒子必须最先关上。([)] 中两种括号数量都对，可看到右圆括号时最上面是方括号，顺序已经错了。

读到右括号有两种即时失败，空栈无从配对，或栈顶类型不合。读完整串还要再查一次栈空，免得漏掉只有左半边的盒子。示例只接收圆括号和方括号。

```python
def match(s):
    stack = []
    for ch in s:
        if ch in '([':
            stack.append(ch)
        elif not stack or stack.pop()+ch not in ('()','[]'):
            return False
    return not stack

print(match('([)]'))
print(match('([])'))
```

### 动手推演

观察失败时已经读到第几个字符，后面的字符还有机会补救吗？

### 随堂练习

输入 (()，最终为什么失败？

- A. 类型不合
- B. 剩一个左括号
- C. 提前遇到右括号

**答案 B**。最后一次只配掉最近的左括号，外层还没关。

### 真题入口

- 202301-Q12 对照出栈前的非空判断，想想为什么要写在访问栈顶之前。

## 06 一次输入可能连续弹出多项

要求栈从底到顶不递增。已有 8、5、3，新来 6。先弹掉 3，露出 5，仍然比 6 小，继续弹。碰到 8 才停，最后把 6 压上去。

若把 while 改成 if，只弹一次就留下 [8,5,6]，违反约定。每弹一次，下一次比较的对象都会变。相等时是否弹也有影响，这里允许并列。

```python
def clean(values):
    stack = []
    for value in values:
        while stack and stack[-1] < value:
            stack.pop()
        stack.append(value)
    return stack

print(clean([8,5,3,6]))
print(clean([8,5,3,5]))
```

### 动手推演

先猜最后一项要赶走几个人，再看每次弹出后的新栈顶。

### 随堂练习

[7,4,2] 再来 9，会弹几次？

- A. 1
- B. 2
- C. 3

**答案 C**。三个都比 9 小，最后靠空栈条件停住。

### 真题入口

- 202601-Q11 每次改变 topb 后，重新定位下一轮读哪一格。

## 07 双栈搬运，转过去以后谁在上面

左栈底到顶为 A、B、C。把 C 拿下来放右栈，它就成了右栈底。再搬 B 和 A，右边从底到顶变成 C、B、A。此时拿右边最上面的恰好是最早来的 A。

把这招用来模拟排队时，右栈有旧人就先服务旧人。若每来一个新人都立刻搬到右栈，新人会直接插队。只有右栈空了才整批转移。

```python
def transfer(left,right):
    if not right:
        while left:
            right.append(left.pop())
    return right.pop()

print(transfer(list('ABC'),[] ))
print(transfer(list('BC'),['A']))
```

### 动手推演

两组都取到 A，比较左栈是否都被清空。

### 随堂练习

左栈 DE，右栈从底到顶 CB，本次取谁？

- A. B
- B. D
- C. E

**答案 A**。右栈非空，直接拿顶上的 B。

### 真题入口

- 202601-Q11 原题并非整批搬运，找出真正会把 B 栈元素压到 A 的条件。

## 08 两边栈顶同时变化，如何避免漏读

A 顶是 6，B 顶是 5。6 大且和为奇数，把 5 放上 A。下一次就该用 5 和 B 的新顶 1 比。和为偶数时也会从 B 拿走元素，只是没有压到 A 上。

内层退出后还有一次单独的弹 B 操作。最后取 A 顶累加。把纸分成 A、B、总和三栏，每次 pop 都划掉一个数，尤其要检查内层结束时 B 是否为空。

```python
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

print(dual([6],[2,7,2,1,5]))
print(dual([6],[4]))
```

### 动手推演

记录哪些 B 元素真正进过 A，哪些直接被丢弃。

### 随堂练习

A 为 [6]，B 为 [3]，最终总和？

- A. 3
- B. 9
- C. 6

**答案 B**。3 先入 A，先加 3 再加 6。

### 真题入口

- 202601-Q11 对照列表版和 top 指针版，逐一匹配压栈、弹栈与累加。
