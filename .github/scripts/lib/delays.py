"""delays.py PACKAGE LONGEST_MS < logcat -v epoch

Says how long PACKAGE was the app in front each time it was opened, according to Android itself. Fails when it was
there longer than LONGEST_MS, or is still there at the end.
"""
import re
import sys

package, longest = sys.argv[1], int(sys.argv[2])
LINE = re.compile(r"\s*(\d+\.\d+)")
IN_FRONT = re.compile(r"[aw]m_set_resumed_activity: \[\d+,([^/]+)/")


def visits(lines):
    """Yields the seconds each visit lasted and the lines from then. A visit that hasn't ended lasts forever."""
    opened_at, story = None, []
    for time, line in lines:
        app = IN_FRONT.search(line)
        if app and app[1] == package:
            opened_at = opened_at or time
        elif app and opened_at is not None:
            yield time - opened_at, story + [line]
            opened_at, story = None, []
        if opened_at is not None:
            story.append(line)
    if opened_at is not None:
        yield float("inf"), story


times = sorted((float(match[1]), line.strip()[:200]) for line in sys.stdin if (match := LINE.match(line)))
all_visits = sorted(visits(times), key=lambda visit: visit[0])
if not all_visits:
    sys.exit("    the app was never in front")

for name, part in (("half", 50), ("90%", 90), ("99%", 99), ("longest", 100)):
    seconds = all_visits[min(len(all_visits) - 1, len(all_visits) * part // 100)][0]
    print(f"    {name}: {seconds * 1000:.0f} ms in front")

too_long = [visit for visit in all_visits if visit[0] * 1000 > longest]
for seconds, story in too_long[-5:]:
    print(f"    {seconds * 1000:.0f} ms:", *story[:30], sep="\n      ")
print(f"    {len(all_visits)} visits, {len(too_long)} longer than {longest} ms")
sys.exit(1 if too_long else 0)
