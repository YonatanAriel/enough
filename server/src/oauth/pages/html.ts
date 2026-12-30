/** Text that is already safe to put into a page. */
export class Html {
  readonly text: string;

  constructor(text: string) {
    this.text = text;
  }
}

/** Builds a page from a template. Every inserted value is escaped, unless it was built by this function itself. */
export function html(parts: TemplateStringsArray, ...values: (string | Html | Html[])[]): Html {
  return new Html(parts.reduce((page, part, index) => page + render(values[index - 1] ?? "") + part));
}

function render(value: string | Html | Html[]): string {
  if (Array.isArray(value)) return value.map(render).join("");
  return value instanceof Html ? value.text : escape(value);
}

const ENTITIES: Record<string, string> = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" };

function escape(text: string): string {
  return text.replace(/[&<>"']/g, (char) => ENTITIES[char] ?? char);
}
