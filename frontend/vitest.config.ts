import { fileURLToPath, URL } from "node:url";

import vue from "@vitejs/plugin-vue";
import { defineConfig } from "vitest/config";

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { "~": fileURLToPath(new URL("./src", import.meta.url)) },
    dedupe: ["vue"],
  },
  test: {
    environment: "jsdom",
    globals: true,
    setupFiles: ["./src/test-setup.ts"],
    include: ["src/**/*.spec.ts"],
    // Fewer workers: starting many at once on a slow disk (WSL over a Windows mount) times out waiting for one.
    maxWorkers: 4,
    coverage: {
      enabled: true,
      reportOnFailure: true,
      provider: "v8",
      reporter: ["text-summary", "lcov"],
      include: ["src/**/*.{ts,vue}"],
      exclude: ["src/**/*.spec.ts", "src/test-setup.ts", "src/shared/types/**"],
    },
  },
});
