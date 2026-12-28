"""Compile the workbook into native text, table, code and image blocks."""
from html.parser import HTMLParser
from pathlib import Path
from subprocess import check_output
from base64 import b64decode
import re, json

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
        item['label'] = labels[q['date']].split()[[10,11,12,15].index(q['number'])]
        item['trace'] = traces[q['id']]
        item['search'] = re.sub(r'<[^>]*>', '', q['statement'])
        for field, html in zip(('statement','explanation','original'),parts):
            parser = Blocks(assets)
            parser.feed(html)
            parser.close()
            parser.flush()
            assert parser.blocks and parser.table is None
            item[field] = parser.blocks
        questions.append(item)
    assert len(questions)==32 and len(list(assets.glob('figure*')))==10
    assert {q['id'] for q in questions} == set(traces)
    from lessons import chapter
    from examples import EXAMPLES
    result = dict(questions=questions, lessons=chapter(questions), searchLessons=chapter(questions,'search'),
                  treeLessons=chapter(questions,'search-tree'), credits=source['credits'], license=source['license'])
    result.update({course:chapter(questions,course) for course in EXAMPLES})
    (assets/'book.json').write_text(json.dumps(result,ensure_ascii=False),encoding='utf8')
