import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as navigation from "~/shared/infrastructure/navigation";
import * as authService from "~/shared/services/auth.service";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import LoginPage from "./LoginPage.vue";

vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));
vi.mock("~/shared/infrastructure/tokenStorage", () => ({
  readRefreshToken: vi.fn(() => null),
  saveRefreshToken: vi.fn(),
  clearRefreshToken: vi.fn(),
}));

function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  return mount(LoginPage, { global: { plugins: [pinia] } });
}

const byId = (wrapper: ReturnType<typeof mountPage>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("LoginPage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should show the validation errors and call nothing when the form is empty", async () => {
    const wrapper = mountPage();

    await byId(wrapper, "auth--page--login-submit-btn").trigger("submit");
    await wrapper.find("form").trigger("submit");

    expect(byId(wrapper, "auth--page--login-email-error-txt").text()).toBe(
      "Escribe un correo válido.",
    );
    expect(byId(wrapper, "auth--page--login-password-error-txt").text()).toBe(
      "Escribe tu contraseña.",
    );
    expect(authService.login).not.toHaveBeenCalled();
  });

  it("should sign in and go home when the credentials are right", async () => {
    vi.mocked(authService.login).mockResolvedValue({
      accessToken: "a",
      tokenType: "Bearer",
      expiresAt: "",
      refreshToken: "r",
      refreshTokenExpiresAt: "",
    });
    vi.mocked(authService.fetchMe).mockResolvedValue({
      id: "u1",
      email: "ana@mail.com",
      displayName: "Ana",
      experienceLevel: null,
      roles: ["STUDENT"],
      createdAt: "",
    });
    const wrapper = mountPage();

    await byId(wrapper, "auth--page--login-email-input").setValue("ana@mail.com");
    await byId(wrapper, "auth--page--login-password-input").setValue("clave-segura-1");
    await wrapper.find("form").trigger("submit");
    await flushPromises();

    expect(authService.login).toHaveBeenCalledWith({
      email: "ana@mail.com",
      password: "clave-segura-1",
    });
    expect(useAuthenticationStore().isAuthenticated).toBe(true);
    expect(navigation.push).toHaveBeenCalledWith("/");
  });

  it("should explain wrong credentials inline and stay on the page", async () => {
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    vi.mocked(authService.login).mockRejectedValue({ response: { status: 401, data: {} } });
    const wrapper = mountPage();

    await byId(wrapper, "auth--page--login-email-input").setValue("ana@mail.com");
    await byId(wrapper, "auth--page--login-password-input").setValue("mala");
    await wrapper.find("form").trigger("submit");
    await flushPromises();

    expect(byId(wrapper, "auth--page--login-error-txt").text()).toBe(
      "Correo o contraseña incorrectos.",
    );
    expect(navigation.push).not.toHaveBeenCalled();
  });

  it("should link to the register screen", () => {
    expect(byId(mountPage(), "auth--page--login-alternative-btn").attributes("href")).toBe(
      "/register",
    );
  });
});
