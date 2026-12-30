"""busy-site.py PORT

Serves a page that never stops changing, and knows whether somebody can see it: while it is visible it reports back.
/seen answers how many milliseconds ago that was.
"""
import sys
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PAGE = b"""<!doctype html><title>Busy</title><p id="count">0</p><script>
let count = 0;
setInterval(() => {
  document.getElementById("count").textContent = ++count;
  if (count % 5 === 0 && document.visibilityState === "visible") fetch("/visible", { method: "POST" });
}, 50);
</script>"""


class BusySite(BaseHTTPRequestHandler):
    seen_at = float("-inf")

    def do_GET(self):
        if self.path == "/seen":
            self.answer(str(int(min(time.monotonic() - BusySite.seen_at, 9999) * 1000)).encode(), "text/plain")
        else:
            self.answer(PAGE, "text/html")

    def do_POST(self):
        BusySite.seen_at = time.monotonic()
        self.answer(b"", "text/plain")

    def answer(self, body, kind):
        self.send_response(200)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *_):
        pass


ThreadingHTTPServer(("127.0.0.1", int(sys.argv[1])), BusySite).serve_forever()
