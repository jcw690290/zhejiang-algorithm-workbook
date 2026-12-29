"""Check the packaged native workbook against its source files."""
import json
from pathlib import Path
import sys
from zipfile import ZipFile

root = Path(__file__).resolve().parent
path = Path(sys.argv[1]) if len(sys.argv)>1 else root/'build/preview.apk'
source = json.loads((root.parent/'data.json').read_text(encoding='utf8'))
traces = json.loads((root.parent/'traces.json').read_text(encoding='utf8'))
with ZipFile(path) as apk:
    assert apk.testzip() is None
    assert not any(name.endswith(('.html','.js','.so')) for name in apk.namelist())
    dex = apk.read('classes.dex')
    assert b'android/webkit/' not in dex and b'io/flutter/' not in dex
    assert b'org/commonmark/parser/Parser' in dex
    assert apk.read('org/commonmark/internal/util/entities.properties')
    for package in ('commonmark','commonmark-ext-gfm-tables','commonmark-ext-gfm-strikethrough'):
        assert apk.read('assets/licenses/'+package+'.txt')
    book = json.loads(apk.read('assets/book.json'))
    questions = book['questions']
    from lessons import chapter
    assert book['lessons'] == chapter(questions)
    assert book['searchLessons'] == chapter(questions,'search')
    assert book['treeLessons'] == chapter(questions,'search-tree')
    for course,count in zip(('arrays','sorting','stack','queue','recursion','advanced','comprehensive'),(12,14,8,10,10,18,18)):
        assert len(book[course])==count and book[course]==chapter(questions,course)
        for lesson in book[course]:
            assert len(lesson['runs'])==2
            for run in lesson['runs']:
                assert all(0<frame['line']<len(lesson['code']) for frame in run['frames'])
                assert 'result' in run['frames'][-1]
    assert len(questions)==len(source['questions'])
    assert all(q['topics'] for q in questions)
    assert {q['id'] for q in questions}==set(traces)
    assert book['format']==1
    pictures = set()
    for q,original in zip(questions,source['questions']):
        for key in ('id','title','topics','answer','paper','number','date','url'):
            assert q[key]==original[key],(q['id'],key)
        assert q['trace']==traces[q['id']]
        assert q['label'] and q['trace']['rows']
        assert all(len(row)==len(q['trace']['columns']) for row in q['trace']['rows'])
        for key in ('statement','explanation','original'):
            assert q[key]
            for kind,value in q[key]:
                assert kind in ('text','heading','code','table','image')
                assert value and 'data:image/' not in str(value)
                if kind=='image':
                    assert apk.read('assets/'+value).startswith((b'\x89PNG',b'\xff\xd8'))
                    pictures.add(value)
                if kind=='table': assert all(len(row)>0 for row in value)
    assert pictures=={n[7:] for n in apk.namelist() if n.startswith('assets/figure')}
print('PASS',path.stat().st_size,'bytes,',len(questions),'questions,',len(pictures),'figures, no WebView')
