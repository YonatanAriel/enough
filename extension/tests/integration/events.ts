type Listener = (...values: any[]) => unknown;

/** One Chrome event, such as chrome.tabs.onUpdated. */
export class FakeEvent {
  private listeners = new Set<Listener>();
  addListener = (listener: Listener) => void this.listeners.add(listener);
  removeListener = (listener: Listener) => void this.listeners.delete(listener);
  emit = (...values: unknown[]) => [...this.listeners].map((listener) => listener(...values));
  clear = () => this.listeners.clear();
}
