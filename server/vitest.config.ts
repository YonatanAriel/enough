import { defineConfig } from "vitest/config";

export default defineConfig({
  test: {
    include: ["test/**/*.test.ts"],
    env: { WRANGLER_SEND_METRICS: "false" },
    testTimeout: 20_000,
    hookTimeout: 60_000,
  },
});
