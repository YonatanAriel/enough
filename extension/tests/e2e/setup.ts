import { execFileSync } from "node:child_process";
import { cpSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";

/**
 * Chrome's own "allow access?" question can't be answered by a test. So most tests use a copy
 * whose only difference is that access to sites is already given. real-build.spec.ts uses the real one.
 */
export default function setup() {
  execFileSync("node", ["scripts/build.mjs"], { stdio: "inherit" });
  mkdirSync(".test", { recursive: true });
  cpSync("dist", ".test/allowed", { recursive: true });
  const manifest = JSON.parse(readFileSync("dist/manifest.json", "utf8"));
  manifest.host_permissions = manifest.optional_host_permissions;
  delete manifest.optional_host_permissions;
  writeFileSync(".test/allowed/manifest.json", JSON.stringify(manifest));

  const subject = ["-subj", "/CN=test", "-days", "2"];
  execFileSync("openssl", ["req", "-x509", "-newkey", "rsa:2048", "-nodes", ...subject, "-keyout", ".test/key.pem", "-out", ".test/cert.pem"], { stdio: "ignore" });
}
