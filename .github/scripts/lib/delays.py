"""delays.py PACKAGE OPENINGS < logcat -v epoch

Pairs each opening of PACKAGE with the guard's next step, prints how the delays spread, and fails when one is missing.
"""
import re
import sys

package, expected = sys.argv[1], int(sys.argv[2])
delays, missed, opened_at, since_opening = [], 0, None, []


def note_missed():
    global missed
    if opened_at is not None:
        missed += 1
        print("    missed:", *since_opening, sep="\n      ")


for line in sorted(sys.stdin, key=lambda text: float((re.match(r"\s*(\d+\.\d+)", text) or [0, 0])[1])):
    time = re.match(r"\s*(\d+\.\d+)", line)
    if not time:
        continue
    now = float(time[1])
    if "START u0" in line and f"cmp={package}/" in line:
        note_missed()
        opened_at, since_opening = now, []
    elif "step HOME" in line and opened_at is not None:
        delays.append((now - opened_at) * 1000)
        opened_at = None
    since_opening.append(line.strip()[:200])
note_missed()

if delays:
    ordered = sorted(delays)
    spread = [f"{name} {ordered[min(len(ordered) - 1, len(ordered) * part // 100)]:.0f} ms"
              for name, part in (("half", 50), ("90%", 90), ("99%", 99), ("slowest", 100))]
    print(f"    {len(delays)} closed, {missed} missed. From opening to closing: " + ", ".join(spread))
sys.exit(0 if missed == 0 and len(delays) == expected else 1)
