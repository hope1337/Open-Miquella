"""Compute character error rate from JSONL; no hidden script/space normalization."""
import json
import sys


def distance(reference, hypothesis):
    row = list(range(len(hypothesis) + 1))
    for i, a in enumerate(reference, 1):
        nxt = [i]
        for j, b in enumerate(hypothesis, 1):
            nxt.append(min(nxt[-1] + 1, row[j] + 1, row[j - 1] + (a != b)))
        row = nxt
    return row[-1]


def evaluate(rows):
    errors = chars = 0
    for row in rows:
        errors += distance(row['reference'], row['hypothesis'])
        chars += len(row['reference'])
    if not chars:
        raise ValueError('Ground truth contains no characters')
    return dict(errors=errors, reference_characters=chars, cer=errors / chars)


if __name__ == '__main__':
    with open(sys.argv[1], encoding='utf-8') as source:
        print(json.dumps(evaluate(json.loads(line) for line in source if line.strip()), indent=2))
