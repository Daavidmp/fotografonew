import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import * as accountService from "../services/account.service";
import ProfilePage from "./ProfilePage.vue";

vi.mock("../services/account.service");

vi.mock("~/shared/services/auth.service");
vi.mock("~/shared/infrastructure/navigation", () => ({ push: vi.fn(() => Promise.resolve()) }));
vi.mock("~/shared/infrastructure/tokenStorage", () => ({
  readRefreshToken: vi.fn(() => "refresh"),
  saveRefreshToken: vi.fn(),
  clearRefreshToken: vi.fn(),
}));

function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const authentication = useAuthenticationStore();
  authentication.accessToken = "a";
  authentication.userInfo = {
    id: "u1",
    email: "ana@mail.com",
    displayName: "Ana García",
    experienceLevel: "BEGINNER",
    roles: ["STUDENT", "CORRECTOR"],
    createdAt: "2026-12-01T00:00:00Z",
  };
  return { wrapper: mount(ProfilePage, { global: { plugins: [pinia] } }), authentication };
}

describe("ProfilePage", () => {
  beforeEach(() => vi.clearAllMocks());

  it("should show who is signed in, their role and experience, with the email masked", () => {
    const { wrapper } = mountPage();

    expect(wrapper.find('[data-testid="account--page--name-txt"]').text()).toBe("Ana García");
    expect(wrapper.find('[data-testid="account--page--email-txt"]').text()).toBe("a••@mail.com");
    expect(wrapper.find('[data-testid="account--page--role-txt"]').text()).toBe("Corrector");
    expect(wrapper.find('[data-testid="account--page--experience-txt"]').text()).toBe(
      "Estoy empezando",
    );
  });

  it("should offer both languages when the language list opens", async () => {
    const { wrapper } = mountPage();

    await wrapper.find('[data-testid="account--page--language-select"]').trigger("click");
    const labels = wrapper.findAll('[role="option"]').map((option) => option.text());

    expect(labels).toEqual(["Español", "English"]);
  });

  it("should sign out when asked", async () => {
    const { wrapper, authentication } = mountPage();
    const logout = vi.spyOn(authentication, "logout").mockResolvedValue();

    await wrapper.find('[data-testid="account--page--logout-btn"]').trigger("click");
    await flushPromises();

    expect(logout).toHaveBeenCalledOnce();
  });

  it("should keep the details hidden until the password is right", async () => {
    vi.mocked(accountService.verifyPassword).mockRejectedValue({ response: { status: 403 } });
    const { wrapper } = mountPage();

    await wrapper
      .find('[data-testid="account--details--unlock-password-input"]')
      .setValue("mala-clave");
    await wrapper.find('[data-testid="account--details--unlock-form-misc"]').trigger("submit");
    await flushPromises();

    expect(wrapper.find('[data-testid="account--details--unlock-error-txt"]').text()).toBe(
      "La contraseña no es correcta.",
    );
    expect(wrapper.find('[data-testid="account--details--form-misc"]').exists()).toBe(false);
  });

  it("should show the full email once unlocked and save only what changed with that password", async () => {
    vi.mocked(accountService.verifyPassword).mockResolvedValue();
    vi.mocked(accountService.updateAccount).mockResolvedValue({
      id: "u1",
      email: "ana@mail.com",
      displayName: "Ana Gil",
      experienceLevel: "BEGINNER",
      roles: ["STUDENT", "CORRECTOR"],
      createdAt: "2026-12-01T00:00:00Z",
    });
    const { wrapper, authentication } = mountPage();

    await wrapper
      .find('[data-testid="account--details--unlock-password-input"]')
      .setValue("clave-segura-1");
    await wrapper.find('[data-testid="account--details--unlock-form-misc"]').trigger("submit");
    await flushPromises();
    const email = wrapper.find('[data-testid="account--details--email-input"]');
    expect((email.element as HTMLInputElement).value).toBe("ana@mail.com");

    await wrapper.find('[data-testid="account--details--name-input"]').setValue("Ana Gil");
    await wrapper.find('[data-testid="account--details--form-misc"]').trigger("submit");
    await flushPromises();

    expect(accountService.updateAccount).toHaveBeenCalledWith({
      currentPassword: "clave-segura-1",
      displayName: "Ana Gil",
    });
    expect(authentication.userInfo?.displayName).toBe("Ana Gil");
    expect(wrapper.find('[data-testid="account--details--saved-txt"]').exists()).toBe(true);
  });
});
