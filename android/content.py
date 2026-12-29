"""Compile the workbook into native text, table, code and image blocks."""
from html.parser import HTMLParser
from pathlib import Path
from subprocess import check_output
from base64 import b64decode
import re, json
from hashlib import sha256

ROOT = Path(__file__).resolve().parent.parent

class Blocks(HTMLParser):
    def __init__(self, assets):
        super().__init__()
        self.assets = assets
        self.blocks = []
        self.buf = ''
        self.kind = 'text'
        self.table = None
        self.lists = []

    def flush(self):
        value = self.buf.rstrip() if self.kind == 'code' else self.buf.strip()
        if value and value != '•' and not (self.kind=='text' and re.fullmatch(r'\d+\.',value)):
            self.blocks.append([self.kind, value])
        self.buf = ''
        self.kind = 'text'

    def handle_starttag(self, tag, attrs):
        if tag == 'br':
            self.buf += '\n'
        elif tag == 'table':
            self.flush()
            self.table = []
        elif tag == 'tr':
            self.table.append([])
        elif tag in ('td','th'):
            self.buf = ''
        elif tag == 'img':
            self.flush()
            header, encoded = dict(attrs)['src'].split(',',1)
            assert header in ('data:image/png;base64','data:image/jpeg;base64')
            name = 'figure%d.%s' % (len(list(self.assets.glob('figure*'))), 'png' if 'png' in header else 'jpg')
            (self.assets/name).write_bytes(b64decode(encoded, validate=True))
            self.blocks.append(['image',name])
        elif self.table is None and tag in ('pre','h1','h2','h3','h4','h5','p','li','ol','ul','figcaption'):
            if tag == 'p' and re.fullmatch(r'(?:•|[0-9]+\.) ',self.buf): return
            self.flush()
            if tag == 'pre': self.kind = 'code'
            elif tag.startswith('h'): self.kind = 'heading'
            elif tag in ('ul','ol'): self.lists.append(int(dict(attrs).get('start',1)) if tag=='ol' else None)
            elif tag == 'li':
                if not self.lists or self.lists[-1] is None: self.buf = '• '
                else:
                    self.buf = str(self.lists[-1])+'. '
                    self.lists[-1] += 1

    def handle_endtag(self, tag):
        if tag in ('td','th'):
            self.table[-1].append(self.buf.strip())
            self.buf = ''
        elif tag == 'table':
            self.blocks.append(['table',self.table])
            self.table = None
            self.buf = ''
        elif tag in ('ol','ul') and self.lists: self.lists.pop()
        elif self.table is None and tag in ('pre','p','li','h1','h2','h3','h4','h5','figcaption'):
            self.flush()

    def handle_data(self, data):
        self.buf += data

def compile_assets(assets):
    source = json.loads((ROOT/'data.json').read_text(encoding='utf8'))
    traces = json.loads((ROOT/'traces.json').read_text(encoding='utf8'))
    # Markdown is parsed at build time only. The APK contains no browser runtime.
    rendered = json.loads(check_output(['node','--input-type=module','-e',"""
        import {marked} from 'marked';
        import fs from 'node:fs';
        const raw=JSON.parse(fs.readFileSync('data.json','utf8'));
        console.log(JSON.stringify(raw.questions.map(q=>
          [q.statement.replace(/^> .*?\\n/,''),q.explanation,q.original].map(s=>marked.parse(s)))));
    """],cwd=ROOT))
    labels = {
        '202301': '冒泡排序 递归计数 栈操作 归并队列',
        '202306': '递归传参 队首移动 连续计数 任务工期',
        '202401': '二分计数 两端取字 链表重排 分桶分组',
        '202406': '判定树 局部高点 链表交换 分段扩容',
        '202501': '有序插入 递归拼接 滑动求和 同分补选',
        '202506': '跳步取字 链长计算 二分边界 仪器预约',
        '202601': '字符扫描 双栈操作 快排基准 滑动窗口',
        '202606': '逆序查找 擂台法 节点删除 动态录用'
    }
    questions = []
    for q, parts in zip(source['questions'],rendered):
        item = {k:q[k] for k in ('id','title','topics','paper','date','number','answer','type','url')}
        assert q['id'] == f"{q['date']}-Q{q['number']}" and re.fullmatch(r'\d{6}', q['date'])
        assert q['topics'] and q['number'] in (10, 11, 12, 15)
        label = q.get('label') or q['topics'][0]
        if q['date'] in labels and not q.get('label'):
            label = labels[q['date']].split()[[10,11,12,15].index(q['number'])]
        item['label'] = label
        item['trace'] = traces[q['id']]
        trace = item['trace']
        assert trace['columns'] and trace['rows'] and all(len(row)==len(trace['columns']) for row in trace['rows'])
        item['search'] = re.sub(r'<[^>]*>', '', q['statement'])
        for field, html in zip(('statement','explanation','original'),parts):
            parser = Blocks(assets)
            parser.feed(html)
            parser.close()
            parser.flush()
            assert parser.blocks and parser.table is None
            item[field] = parser.blocks
        questions.append(item)
    assert questions and len(questions)==len(traces)
    assert {q['id'] for q in questions} == set(traces)
    from lessons import chapter, parse_lessons
    from examples import EXAMPLES
    result = dict(questions=questions, lessons=chapter(questions), searchLessons=chapter(questions,'search'),
                  treeLessons=chapter(questions,'search-tree'), credits=source['credits'], license=source['license'])
    result.update({course:chapter(questions,course) for course in EXAMPLES})
    result.update(format=1, extra=[], images={p.name:sha256(p.read_bytes()).hexdigest() for p in assets.glob('figure*')})
    for path in sorted((ROOT/'lessons/extra').glob('*.md')):
        assert re.fullmatch(r'[a-z0-9-]{1,50}', path.stem), path
        header = path.read_text(encoding='utf8').split('\n## ', 1)[0].strip().split('\n', 1)
        assert header[0].startswith('# ') and header[0][2:].strip(), path
        result['extra'].append(dict(key=path.stem, name=header[0][2:].strip(),
            description=header[-1].strip() if len(header)>1 else '拓展学习',
            lessons=parse_lessons(path, None, set(traces))))
    (assets/'book.json').write_text(json.dumps(result,ensure_ascii=False),encoding='utf8')
