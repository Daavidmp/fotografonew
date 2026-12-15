// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiService } from "~/shared/services/httpClient";
import { ACCOUNT_URLS, updateAccount, verifyPassword } from "./account.service";

vi.mock("~/shared/services/httpClient", () => ({
  apiService: { post: vi.fn(), patch: vi.fn() },
}));

describe("account.service", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should check the password without letting the interceptor toast a wrong one", async () => {
    vi.mocked(apiService.post).mockResolvedValue({ data: undefined } as never);

    await verifyPassword("clave-segura-1");

    expect(apiService.post).toHaveBeenCalledWith(
      ACCOUNT_URLS.verifyPassword,
      { password: "clave-segura-1" },
      { skipFeedbackInterceptor: true },
    );
  });

  it("should send the changes with PATCH and return the updated user", async () => {
    vi.mocked(apiService.patch).mockResolvedValue({
      data: { id: "u", displayName: "Ana Gil" },
    } as never);

    const user = await updateAccount({ currentPassword: "clave", displayName: "Ana Gil" });

    expect(apiService.patch).toHaveBeenCalledWith(
      ACCOUNT_URLS.me,
      { currentPassword: "clave", displayName: "Ana Gil" },
      { skipFeedbackInterceptor: true },
    );
    expect(user.displayName).toBe("Ana Gil");
  });
});
