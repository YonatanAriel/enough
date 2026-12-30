/** Time is stored per quarter of an hour since the Unix epoch, the same as Bucket.kt. */
export const BUCKET_SECONDS = 15 * 60;

export function bucketAt(seconds: number): number {
  return Math.floor(seconds / BUCKET_SECONDS);
}
