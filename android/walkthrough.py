"""Record the two fixed input sets for each native lesson at build time."""
import copy
import inspect
import sys
from examples import EXAMPLES


def record(function, inputs, expected):
    frames = []
    calls = []
    entered = 0
    def capture(frame, event, value):
        nonlocal entered
        if frame.f_code is not function.__code__:
            return None
        if event == 'call':
            entered += 1
            calls.append(', '.join(map(repr, frame.f_locals.values())))
        if event in ('line', 'return'):
            state = {key: [repr(item) for item in data] if isinstance(data, list) else repr(data)
                     for key, data in frame.f_locals.items()}
            step = dict(line=frame.f_lineno-function.__code__.co_firstlineno,
                        state=state, calls=list(calls), entered=entered)
            if event == 'return':
                step['result'] = repr(value)
                calls.pop()
            frames.append(step)
        return capture
    previous = sys.gettrace()
    try:
        sys.settrace(capture)
        actual = function(*copy.deepcopy(inputs))
    finally:
        sys.settrace(previous)
    assert actual == expected and frames[-1]['result'] == repr(expected), function.__name__
    return dict(input=repr(inputs), frames=frames)


def walkthrough(course, index, reading):
    function, *cases = EXAMPLES[course][index]
    code = inspect.getsource(function).rstrip()
    assert code in reading, function.__name__
    result = dict(code=code.splitlines(), runs=[record(function,*case) for case in cases])
    if course == 'advanced':
        from advanced_notes import explain
        explain(function, **result)
        result['guided'] = True
    if course == 'comprehensive':
        from comprehensive import NOTES
        cues = NOTES[function]
        for run in result['runs']:
            for frame in run['frames']:
                line = result['code'][frame['line']].strip()
                if line in cues:
                    frame['note'] = cues[line]
        result['guided'] = True
    return result
