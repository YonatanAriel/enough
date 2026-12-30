import { execFileSync } from "node:child_process";
import { cpSync, readFileSync, rmSync } from "node:fs";

// Everything sits in one folder, so unpacking gives exactly the folder that Chrome asks for.
const { version } = JSON.parse(readFileSync("dist/manifest.json", "utf8"));
const file = `enough-extension-${version}.zip`;
rmSync(file, { force: true });
rmSync(".test/zip", { recursive: true, force: true });
cpSync("dist", ".test/zip/enough-extension", { recursive: true });
execFileSync("zip", ["-qrX", `../../${file}`, "enough-extension"], { cwd: ".test/zip" });
console.log(file);
