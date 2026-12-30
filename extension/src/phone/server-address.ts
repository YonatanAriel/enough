/** Reads the address of the owner's server. Plain http would show the key to the network, so only this computer may use it. */
export function parseServerAddress(input: string): string | null {
  const text = input.trim();
  if (!URL.canParse(text)) return null;
  const { protocol, hostname, origin, username } = new URL(text);
  const local = hostname === "localhost" || hostname === "127.0.0.1";
  const allowed = protocol === "https:" || (protocol === "http:" && local);
  return allowed && !username ? origin : null;
}
