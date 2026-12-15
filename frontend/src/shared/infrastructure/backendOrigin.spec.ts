import { afterEach, describe, expect, it, vi } from "vitest";

async function load(apiUrl?: string) {
  vi.resetModules();
  if (apiUrl !== undefined) vi.stubEnv("VITE_API_URL", apiUrl);
  return import("./backendOrigin");
}

describe("backendOrigin", () => {
  afterEach(() => vi.unstubAllEnvs());

  it("should keep the path relative when no backend address is configured", async () => {
    const { backendUrl, backendSocketUrl } = await load("");

    expect(backendUrl("/api/me")).toBe("/api/me");
    expect(backendSocketUrl("/ws/chat")).toBe(`ws://${location.host}/ws/chat`);
  });

  it("should point at the configured backend, with wss for the socket, when the web lives elsewhere", async () => {
    const { backendUrl, backendSocketUrl } = await load("https://api.example.com/");

    expect(backendUrl("/api/me")).toBe("https://api.example.com/api/me");
    expect(backendSocketUrl("/ws/chat")).toBe("wss://api.example.com/ws/chat");
  });
});
