export type Parse<T> = (value: unknown) => T;
export type Fields = Record<string, unknown>;

/** Something in a body is wrong. The place is put together on the way out, so good bodies cost nothing extra. */
export class FieldProblem extends Error {
  place = "";

  /** Names the place, never the value. */
  describe(): string {
    return `${this.place.replace(/^\./, "") || "body"}: ${this.message}`;
  }
}

export function refuse(problem: string): never {
  throw new FieldProblem(problem);
}

function parseAt<T>(place: string | number, parse: Parse<T>, value: unknown): T {
  try {
    return parse(value);
  } catch (error) {
    if (error instanceof FieldProblem) {
      error.place = (typeof place === "number" ? `[${place}]` : `.${place}`) + error.place;
    }
    throw error;
  }
}

export function asObject(value: unknown): Fields {
  if (typeof value !== "object" || value === null || Array.isArray(value)) refuse("must be an object");
  return value as Fields;
}

export function field<T>(fields: Fields, name: string, parse: Parse<T>): T {
  return parseAt(name, parse, fields[name]);
}

/** Undefined when the field is missing or null. */
export function maybe<T>(fields: Fields, name: string, parse: Parse<T>): T | undefined {
  const value = fields[name];
  return value === undefined || value === null ? undefined : parseAt(name, parse, value);
}

export function integer(min: number, max: number): Parse<number> {
  return (value) => {
    if (typeof value !== "number" || !Number.isSafeInteger(value) || value < min || value > max) {
      refuse(`must be a whole number from ${min} to ${max}`);
    }
    return value;
  };
}

export function text(maxLength: number, pattern: RegExp = NO_CONTROL_CHARACTERS): Parse<string> {
  return (value) => {
    if (typeof value !== "string") refuse("must be text");
    if (value.length > maxLength) refuse(`must have at most ${maxLength} characters`);
    if (!pattern.test(value)) refuse("has characters that don't belong there");
    return value;
  };
}

export const flag: Parse<boolean> = (value) => {
  if (typeof value !== "boolean") refuse("must be true or false");
  return value;
};

export function oneOf<T extends string>(choices: readonly T[]): Parse<T> {
  return (value) => choices.find((choice) => choice === value) ?? refuse(`must be one of ${choices.join(", ")}`);
}

export function listOf<T>(parse: Parse<T>, maxItems: number): Parse<T[]> {
  return (value) => {
    if (!Array.isArray(value)) refuse("must be a list");
    if (value.length > maxItems) refuse(`must have at most ${maxItems} items`);
    return value.map((item, index) => parseAt(index, parse, item));
  };
}

export function setOf<T>(parse: Parse<T>, maxItems: number): Parse<T[]> {
  const list = listOf(parse, maxItems);
  return (value) => [...new Set(list(value))];
}

/** Letters of every script are fine. Control characters and marks that turn text around are not. */
const NO_CONTROL_CHARACTERS = /^[^\u0000-\u001f\u007f-\u009f\u202a-\u202e\u2066-\u2069]*$/;
