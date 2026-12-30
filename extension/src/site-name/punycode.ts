/** RFC 3492. Browsers have this inside but give pages no way to use it. */
const BASE = 36;
const T_MIN = 1;
const T_MAX = 26;

/** The longest label the web allows is 63 characters, "xn--" included. Longer ones are made to break decoders. */
const LONGEST = 59;

/** Only Hebrew names are shown decoded: letters of other scripts can imitate a well-known address. */
const HEBREW_ONLY = /^[\u05D0-\u05EA0-9-]+$/;

export function decodeLabel(encoded: string): string | null {
  if (encoded.length > LONGEST) return null;
  const split = encoded.lastIndexOf("-");
  const output = split > 0 ? [...encoded.slice(0, split)].map((letter) => letter.codePointAt(0)!) : [];
  let code = 128;
  let position = 0;
  let bias = 72;

  for (let index = split > 0 ? split + 1 : 0; index < encoded.length; ) {
    const before = position;
    for (let weight = 1, k = BASE; ; k += BASE) {
      const digit = digitOf(encoded.charCodeAt(index++));
      if (digit === null) return null;
      position += digit * weight;
      const threshold = Math.min(T_MAX, Math.max(T_MIN, k - bias));
      if (digit < threshold) break;
      weight *= BASE - threshold;
    }
    const length = output.length + 1;
    bias = adapt(position - before, length, before === 0);
    code += Math.floor(position / length);
    position %= length;
    if (!(code <= 0x10ffff)) return null;
    output.splice(position++, 0, code);
  }
  const text = String.fromCodePoint(...output);
  return HEBREW_ONLY.test(text) ? text : null;
}

function digitOf(charCode: number): number | null {
  if (charCode >= 97 && charCode <= 122) return charCode - 97;
  if (charCode >= 48 && charCode <= 57) return charCode - 48 + 26;
  return null;
}

function adapt(delta: number, length: number, first: boolean): number {
  let rest = Math.floor(delta / (first ? 700 : 2));
  rest += Math.floor(rest / length);
  let k = 0;
  while (rest > ((BASE - T_MIN) * T_MAX) / 2) {
    rest = Math.floor(rest / (BASE - T_MIN));
    k += BASE;
  }
  return k + Math.floor(((BASE - T_MIN + 1) * rest) / (rest + 38));
}
