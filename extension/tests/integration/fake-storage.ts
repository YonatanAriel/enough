import type { FakeEvent } from "./events";

/** One storage area. Values are copied, as in Chrome, so sharing an object by mistake shows up. */
export class FakeStorage {
  data: Record<string, unknown> = {};
  constructor(private name: string, private onChanged: FakeEvent) {}

  get = async (keys?: string | string[]) => {
    const wanted = keys === undefined ? Object.keys(this.data) : [keys].flat();
    return structuredClone(Object.fromEntries(wanted.filter((key) => key in this.data).map((key) => [key, this.data[key]])));
  };
  set = async (values: Record<string, unknown>) => {
    const changed = Object.entries(structuredClone(values)).filter(([key, value]) => JSON.stringify(this.data[key]) !== JSON.stringify(value));
    if (changed.length === 0) return;
    const changes = Object.fromEntries(changed.map(([key, newValue]) => [key, { oldValue: this.data[key], newValue }]));
    Object.assign(this.data, Object.fromEntries(changed));
    this.onChanged.emit(changes, this.name);
  };
  setAccessLevel = async ({ accessLevel }: { accessLevel: string }) => void (this.openTo = accessLevel);
  openTo = "TRUSTED_AND_UNTRUSTED_CONTEXTS";
  remove = async (key: string) => void delete this.data[key];
}
