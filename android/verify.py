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
    assert len(questions)==len(source['questions'])==32
    assert len({t for q in questions for t in q['topics']})==17
    assert {q['id'] for q in questions}==set(traces)
    assert len({q['date'] for q in questions})==8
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
    assert len(pictures)==10
print('PASS',path.stat().st_size,'bytes, 32 questions, 17 topics, 10 figures, 32 traces, 11 lessons, no WebView')
