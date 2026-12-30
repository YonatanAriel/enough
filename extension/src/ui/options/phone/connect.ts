import { fetchRules } from "../../../phone/fetch-rules";
import { parseServerAddress } from "../../../phone/server-address";
import { serverPattern } from "../../../storage/access";
import type { SyncProblem } from "../../../storage/keys";
import { save } from "../../../storage/store";
import { returnUnusedAccess } from "../edit-rules";

export type ConnectProblem = SyncProblem | "badAddress" | "noAccess";

/** Saves the connection only after it worked once. Call it straight from a click: Chrome asks for access. */
export async function connect(typedAddress: string, typedKey: string): Promise<ConnectProblem | null> {
  const address = parseServerAddress(typedAddress);
  if (!address) return "badAddress";
  if (!(await chrome.permissions.request({ origins: [serverPattern(address)] }))) return "noAccess";

  const key = typedKey.trim();
  const answer = await fetchRules(address, key);
  if ("problem" in answer) {
    await returnUnusedAccess();
    return answer.problem;
  }
  if (!(await chrome.permissions.contains({ origins: [serverPattern(address)] }))) return "noAccess";
  await save({ phone: { address, rules: answer.ruleSet, checkedAt: Date.now(), problem: null }, phoneKey: key });
  return null;
}

/** Removes the key, the phone's rules and the access to the server. */
export async function disconnect(): Promise<void> {
  await save({ phone: null, phoneKey: null });
  await returnUnusedAccess();
}
