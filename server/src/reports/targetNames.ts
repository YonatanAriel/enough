import { readableName } from "../text/readableName.ts";

/**
 * Joins the names of apps to rows with a `target`. The package is worked out from the target, and not the other way
 * round, because only then the name is found by its key. Otherwise every row would walk through all names.
 */
export const JOIN_APP_NAMES = `
  LEFT JOIN app_names ON package = substr(target, 5) AND target >= 'app:' AND target < 'app;'`;

/** The app's name, or else the target without its kind. */
export const TARGET_NAME = "coalesce(label, substr(target, instr(target, ':') + 1)) AS name";

/** Cleans a name again on its way out, because an older version may have saved it with something hidden in it. */
export function withReadableName<T extends { name: string }>(row: T): T {
  return { ...row, name: readableName(row.name, row.name.length) };
}
