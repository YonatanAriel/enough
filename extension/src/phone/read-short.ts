/** Reads an answer piece by piece and stops as soon as it is too long, so it can't fill the memory. null means too long. */
export async function readShort(response: Response, longest: number): Promise<string | null> {
  if (Number(response.headers.get("content-length")) > longest) return null;
  if (!response.body) return "";
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let text = "";
  for (let size = 0; ; ) {
    const { done, value } = await reader.read();
    if (done) return text + decoder.decode();
    size += value.byteLength;
    if (size > longest) {
      void reader.cancel().catch(() => undefined);
      return null;
    }
    text += decoder.decode(value, { stream: true });
  }
}
