import { readFileSync } from "node:fs";
import { createServer, type Server } from "node:https";
import type { AddressInfo } from "node:net";

/** Stands in for the whole web: every host name leads here. */
export interface Web {
  port: number;
  /** Every page visit that reached the server, as host + path. */
  visits: string[];
  /** What the owner's server answers to GET /v1/rules, by key. */
  rules: { key: string; body: unknown; down: boolean };
  close: () => void;
}

const page = (title: string, body = "", script = "") =>
  `<!doctype html><title>${title}</title><h1>${title}</h1>${body}<script>${script}</script>`;

const PAGES: Record<string, string> = {
  "/links": page("links", `<a id="site" href="https://www.instagram.com/">go</a><iframe id="embed" src="https://www.instagram.com/embed"></iframe>`),
  "/worker": page("from network", "", `navigator.serviceWorker.register("/worker.js").then(() => navigator.serviceWorker.ready).then(() => { document.title = "ready"; });`),
};
const WORKER = `
  addEventListener("install", () => skipWaiting());
  addEventListener("activate", (event) => event.waitUntil(clients.claim()));
  addEventListener("fetch", (event) => {
    if (event.request.mode === "navigate")
      event.respondWith(new Response("<title>from worker</title><h1>from worker</h1>", { headers: { "content-type": "text/html" } }));
  });`;

export async function startWeb(): Promise<Web> {
  const web: Web = { port: 0, visits: [], rules: { key: "right-key", body: null, down: false }, close: () => server.close() };
  const server: Server = createServer({ key: readFileSync(".test/key.pem"), cert: readFileSync(".test/cert.pem") }, (request, response) => {
    const host = request.headers.host ?? "";
    const path = request.url ?? "/";
    if (host === "server.example") return answerRules();
    if (path === "/worker.js") return send(200, "text/javascript", WORKER);
    if (path === "/favicon.ico") return send(404, "text/plain", "");
    web.visits.push(host + path);
    if (path === "/endless") return void response.writeHead(200, { "content-type": "text/html" }).write("<title>endless</title><p>".padEnd(2000, "x"));
    send(200, "text/html", PAGES[path] ?? page(host + path));

    function send(status: number, type: string, body: string) {
      response.writeHead(status, { "content-type": type }).end(body);
    }
    function answerRules() {
      if (web.rules.down) return request.socket.destroy();
      if (path === "/v1/rules" && request.headers.authorization === `Bearer ${web.rules.key}`) return send(200, "application/json", JSON.stringify(web.rules.body));
      send(401, "application/json", "{}");
    }
  });
  await new Promise<void>((ready) => server.listen(0, "127.0.0.1", ready));
  web.port = (server.address() as AddressInfo).port;
  return web;
}
