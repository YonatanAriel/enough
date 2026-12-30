import { isLoopback } from "../src/http/loopback.ts";
import { encodeConnection } from "./connectionCode.ts";
import { newKeys } from "./newKeys.ts";

/** Makes the keys on this computer and prints them once. Nothing is written to a file or sent anywhere. */
async function setUp(address: string | undefined): Promise<void> {
  const url = readAddress(address);
  if (url === null) {
    console.error("Usage: npm run setup -- https://enough.<your-subdomain>.workers.dev");
    console.error("The address is printed by `npm run deploy`. For a local trial use http://localhost:8787");
    process.exitCode = 1;
    return;
  }

  const { owner, phone, extension, hashes } = await newKeys();
  console.log(`
1. Save these in your password manager now. They are shown only this once.

   Owner key (you type it when an assistant asks to connect):
   ${owner}

   Connection code for the phone:
   ${encodeConnection({ url: url.origin, key: phone })}

   Connection code for the browser extension:
   ${encodeConnection({ url: url.origin, key: extension })}

2. ${isLoopback(url) ? localStep(hashes) : cloudStep(hashes)}
`);
}

function readAddress(address: string | undefined): URL | null {
  if (address === undefined || !URL.canParse(address)) return null;
  const url = new URL(address);
  return url.protocol === "https:" || isLoopback(url) ? url : null;
}

function cloudStep(hashes: Record<string, string>): string {
  return `Give the server the fingerprints of the keys. They can't be turned back into the keys:

   echo '${JSON.stringify(hashes)}' | npx wrangler secret bulk`;
}

function localStep(hashes: Record<string, string>): string {
  const lines = Object.entries(hashes).map(([name, hash]) => `   ${name}=${hash}`);
  return `Put these lines into the file .dev.vars (git ignores it):\n\n${lines.join("\n")}`;
}

await setUp(process.argv[2]);
