export function toMinutes(seconds: number): number {
  return Math.round(seconds / 60);
}

/** Such as `2 h 5 min`. */
export function spoken(seconds: number): string {
  const minutes = toMinutes(seconds);
  if (minutes === 0) return seconds > 0 ? "under a minute" : "0 min";
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return [hours > 0 ? `${hours} h` : "", rest > 0 ? `${rest} min` : ""].filter(Boolean).join(" ");
}
