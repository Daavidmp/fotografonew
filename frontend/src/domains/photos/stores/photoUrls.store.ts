import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import { fetchPhoto } from "../services/photos.service";

/** A temporary link is reused until a minute before it expires, then asked for again. */
const EXPIRY_MARGIN_MS = 60_000;

interface CachedUrl {
  url: string;
  expiresAt: number;
}

/** Temporary download links by photo id, so a list of the same photos does not ask the backend again and again. */
export const usePhotoUrlsStore = defineStore("photoUrls", () => {
  // ── State ──
  const cache = ref<Record<string, CachedUrl>>({});

  // ── Actions ──
  async function ensureUrl(photoId: string): Promise<string> {
    const cached = cache.value[photoId];
    if (cached && cached.expiresAt - EXPIRY_MARGIN_MS > Date.now()) return cached.url;

    const photo = await fetchPhoto(photoId);
    cache.value[photoId] = { url: photo.url, expiresAt: new Date(photo.urlExpiresAt).getTime() };
    return photo.url;
  }

  useSessionReset(() => {
    cache.value = {};
  });

  return { ensureUrl };
});
