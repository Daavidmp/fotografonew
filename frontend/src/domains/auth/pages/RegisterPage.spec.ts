import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import * as authService from "~/shared/services/auth.service";
import RegisterPage from "./RegisterPage.vue";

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
  return mount(RegisterPage, { global: { plugins: [pinia] } });
}

const byId = (wrapper: ReturnType<typeof mountPage>, id: string) =>
  wrapper.find(`[data-testid="${id}"]`);

describe("RegisterPage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should offer the three experience levels when the level list opens", async () => {
    const wrapper = mountPage();
    await byId(wrapper, "auth--page--register-level-select").trigger("click");
    const options = wrapper.findAll('[role="option"]');

    expect(options.map((option) => option.text())).toEqual([
      "Estoy empezando",
      "Practico a menudo",
      "Quiero perfeccionar",
    ]);
  });

  it("should refuse a short password before calling the backend", async () => {
    const wrapper = mountPage();

    await byId(wrapper, "auth--page--register-name-input").setValue("Ana");
    await byId(wrapper, "auth--page--register-email-input").setValue("ana@mail.com");
    await byId(wrapper, "auth--page--register-password-input").setValue("corta");
    await wrapper.find("form").trigger("submit");

    expect(byId(wrapper, "auth--page--register-password-error-txt").text()).toBe(
      "La contraseña debe tener al menos 8 caracteres.",
    );
    expect(authService.register).not.toHaveBeenCalled();
  });

  it("should register with the chosen experience level and sign in", async () => {
    vi.mocked(authService.register).mockResolvedValue({
      id: "u",
      email: "",
      displayName: "",
      experienceLevel: null,
      roles: [],
      createdAt: "",
    });
    vi.mocked(authService.login).mockResolvedValue({
      accessToken: "a",
      tokenType: "Bearer",
      expiresAt: "",
      refreshToken: "r",
      refreshTokenExpiresAt: "",
    });
    vi.mocked(authService.fetchMe).mockResolvedValue({
      id: "u",
      email: "",
      displayName: "Ana",
      experienceLevel: null,
      roles: ["STUDENT"],
      createdAt: "",
    });
    const wrapper = mountPage();

    await byId(wrapper, "auth--page--register-name-input").setValue("  Ana ");
    await byId(wrapper, "auth--page--register-email-input").setValue("ana@mail.com");
    await byId(wrapper, "auth--page--register-password-input").setValue("clave-segura-1");
    await byId(wrapper, "auth--page--register-level-select").trigger("click");
    await byId(wrapper, "auth--page--register-level-option-ADVANCED-btn").trigger("click");
    await wrapper.find("form").trigger("submit");
    await flushPromises();

    expect(authService.register).toHaveBeenCalledWith({
      email: "ana@mail.com",
      password: "clave-segura-1",
      displayName: "Ana",
      experienceLevel: "ADVANCED",
    });
  });

  it("should say the email is taken when the backend answers 409", async () => {
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    vi.mocked(authService.register).mockRejectedValue({ response: { status: 409, data: {} } });
    const wrapper = mountPage();

    await byId(wrapper, "auth--page--register-name-input").setValue("Ana");
    await byId(wrapper, "auth--page--register-email-input").setValue("ana@mail.com");
    await byId(wrapper, "auth--page--register-password-input").setValue("clave-segura-1");
    await wrapper.find("form").trigger("submit");
    await flushPromises();

    expect(byId(wrapper, "auth--page--register-error-txt").text()).toBe(
      "Ya existe una cuenta con ese correo.",
    );
  });
});
