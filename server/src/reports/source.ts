import { loadPhone } from "../history/phone.ts";
import { OwnerDays } from "../time/ownerDays.ts";
import { TimeZone } from "../time/timeZone.ts";
import { ReportProblem, type Source } from "./report.ts";

export async function openSource(db: D1Database, now: number): Promise<Source> {
  const phone = await loadPhone(db);
  if (phone === null) throw new ReportProblem("There is no data yet: the phone has never synced with this server.");
  const { dayStartMinute = 0, dayStartChange } = phone.rules ?? {};
  const days = new OwnerDays(new TimeZone(phone.timeZone), dayStartMinute, dayStartChange);
  return { db, phone, days, today: days.dayAt(now), now };
}
