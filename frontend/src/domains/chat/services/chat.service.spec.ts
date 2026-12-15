// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import {
  CHAT_URLS,
  fetchConversationByCorrection,
  fetchConversations,
  fetchMessages,
  markConversationRead,
  openDirectConversation,
  sendMessage,
} from "./chat.service";

vi.mock("~/shared/services/httpClient", () => ({ apiService: { get: vi.fn(), post: vi.fn() } }));

describe("chat.service", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(apiService.get).mockResolvedValue({ data: "dto" } as never);
    vi.mocked(apiService.post).mockResolvedValue({ data: "dto" } as never);
  });

  it("should list conversations page by page", async () => {
    expect(await fetchConversations(1, 20)).toBe("dto");
    expect(apiService.get).toHaveBeenCalledWith(CHAT_URLS.conversations, {
      params: { page: 1, size: 20 },
    });
  });

  it("should page messages with the id of the oldest one held", async () => {
    await fetchMessages("c1", "m9", 30);
    expect(apiService.get).toHaveBeenCalledWith("/api/conversations/c1/messages", {
      params: { before: "m9", size: 30 },
    });
  });

  it("should find the chat of a correction", async () => {
    await fetchConversationByCorrection("k1");
    expect(apiService.get).toHaveBeenCalledWith("/api/conversations/by-correction/k1");
  });

  it("should send a photo with its caption and mark a chat read", async () => {
    await sendMessage("c1", { photoId: "p1", body: "mira" });
    await markConversationRead("c1");

    expect(apiService.post).toHaveBeenNthCalledWith(1, "/api/conversations/c1/messages", {
      photoId: "p1",
      body: "mira",
    });
    expect(apiService.post).toHaveBeenNthCalledWith(2, "/api/conversations/c1/read");
  });

  it("should not let the interceptor toast a 403 when opening a direct chat, only that status", async () => {
    await openDirectConversation("u2");

    const config = vi.mocked(apiService.post).mock.calls[0]![2]!;
    const skip = config.skipFeedbackInterceptor as (error: unknown) => boolean;
    expect(apiService.post).toHaveBeenCalledWith(
      CHAT_URLS.conversations,
      { userId: "u2" },
      expect.anything(),
    );
    expect(skip({ response: { status: 403 } })).toBe(true);
    expect(skip({ response: { status: 500 } })).toBe(false);
  });
});
