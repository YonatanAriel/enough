/** Everything the server knows, sign-ins of assistants included. */
export async function wipeAll(db: D1Database): Promise<void> {
  const tables = ["usage", "unlocks", "blocks", "app_names", "phone", "grants", "attempts"];
  await db.batch(tables.map((table) => db.prepare(`DELETE FROM ${table}`)));
}

/** Signs out every assistant. Their codes and tokens go with their grants. */
export async function endAllGrants(db: D1Database): Promise<void> {
  await db.prepare("DELETE FROM grants").run();
}
