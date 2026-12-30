import { cp, mkdir, rm } from "node:fs/promises";
import { build } from "esbuild";

const OUT = "dist";
const FONTS = {
  karantina: ["latin-700", "hebrew-700"],
  "ibm-plex-sans-hebrew": ["latin-400", "hebrew-400", "latin-600", "hebrew-600"],
};

await rm(OUT, { recursive: true, force: true });
await cp("public", OUT, { recursive: true });
await mkdir(`${OUT}/fonts`, { recursive: true });
for (const [font, cuts] of Object.entries(FONTS)) {
  const from = `node_modules/@fontsource/${font}`;
  for (const cut of cuts) await cp(`${from}/files/${font}-${cut}-normal.woff2`, `${OUT}/fonts/${font}-${cut}-normal.woff2`);
  await cp(`${from}/LICENSE`, `${OUT}/fonts/${font}-LICENSE.txt`);
}

await cp("node_modules/preact/LICENSE", `${OUT}/preact-LICENSE.txt`);
await cp("../LICENSE", `${OUT}/LICENSE.txt`);

const shared = { bundle: true, target: "chrome125", logLevel: "warning" };
// Not minified: anyone may open the built files and see that they match the source.
await build({
  ...shared,
  format: "esm",
  jsx: "automatic",
  jsxImportSource: "preact",
  outdir: OUT,
  entryPoints: {
    background: "src/background/index.ts",
    popup: "src/ui/popup/main.tsx",
    options: "src/ui/options/main.tsx",
    blocked: "src/ui/blocked/main.tsx",
  },
});
await build({
  ...shared,
  outdir: OUT,
  external: ["fonts/*"],
  entryPoints: { popup: "src/ui/popup/popup.css", options: "src/ui/options/options.css", blocked: "src/ui/blocked/blocked.css" },
});
console.log(`Built into ${OUT}/`);
