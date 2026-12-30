import { read, save } from "../storage/store";
import { fetchRules } from "./fetch-rules";

/** Fetches the phone's rules. When that fails, the last good ones stay in force. */
export async function syncPhone(): Promise<void> {
  const { phone, phoneKey } = await read("phone", "phoneKey");
  if (!phone || !phoneKey) return;

  const answer = await fetchRules(phone.address, phoneKey);

  // The owner may have disconnected, or connected elsewhere, while we waited.
  const { phone: current, phoneKey: currentKey } = await read("phone", "phoneKey");
  if (current?.address !== phone.address || currentKey !== phoneKey) return;
  await save({
    phone:
      "ruleSet" in answer
        ? { ...current, rules: answer.ruleSet, checkedAt: Date.now(), problem: null }
        : { ...current, problem: answer.problem },
  });
  // Disconnected in the very moment of saving: leave nothing behind.
  if ((await read("phoneKey")).phoneKey === null) await save({ phone: null });
}
