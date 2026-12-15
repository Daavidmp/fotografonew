import { beforeEach, describe, expect, it, vi } from "vitest";
import { flushPromises, mount } from "@vue/test-utils";
import { createPinia, setActivePinia } from "pinia";
import { useAuthenticationStore } from "~/shared/stores/authentication";
import ProfilePage from "./ProfilePage.vue";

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

  it("should show who is signed in, their role and experience", () => {
    const { wrapper } = mountPage();

    expect(wrapper.find('[data-testid="account--page--name-txt"]').text()).toBe("Ana García");
    expect(wrapper.find('[data-testid="account--page--email-txt"]').text()).toBe("ana@mail.com");
    expect(wrapper.find('[data-testid="account--page--role-txt"]').text()).toBe("Corrector");
    expect(wrapper.find('[data-testid="account--page--experience-txt"]').text()).toBe(
      "Estoy empezando",
    );
  });

  it("should offer both languages", () => {
    const { wrapper } = mountPage();

    const labels = wrapper
      .findAll('[data-testid="account--page--language-select"] option')
      .map((option) => option.text());

    expect(labels).toEqual(["Español", "English"]);
  });

  it("should sign out when asked", async () => {
    const { wrapper, authentication } = mountPage();
    const logout = vi.spyOn(authentication, "logout").mockResolvedValue();

    await wrapper.find('[data-testid="account--page--logout-btn"]').trigger("click");
    await flushPromises();

    expect(logout).toHaveBeenCalledOnce();
  });
});
