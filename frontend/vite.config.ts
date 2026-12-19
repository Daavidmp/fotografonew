import { fileURLToPath, URL } from "node:url";

import tailwindcss from "@tailwindcss/vite";
import vue from "@vitejs/plugin-vue";
import { defineConfig, type ProxyOptions } from "vite";
import { VitePWA } from "vite-plugin-pwa";

const BACKEND = "http://localhost:8080";

type ProxyServer = Parameters<NonNullable<ProxyOptions["configure"]>>[0];
const dropOrigin = (proxy: ProxyServer) => {
  proxy.on("proxyReq", (request) => request.removeHeader("origin"));
  proxy.on("proxyReqWs", (request) => request.removeHeader("origin"));
};

export default defineConfig({
  plugins: [
    vue(),
    tailwindcss(),
    // Installable on desktop and mobile from the browser: manifest, icons and a service worker that keeps the
    // app shell offline. The API and the chat socket are never cached: their data must always be live.
    VitePWA({
      registerType: "autoUpdate",
      injectRegister: "auto",
      includeAssets: ["favicon.png", "apple-touch-icon.png"],
      manifest: {
        id: "/",
        name: "Photography Now",
        short_name: "Photo Now",
        description:
          "Aprende fotografía: profesores que corrigen tus fotos, clases grabadas y retos.",
        lang: "es",
        start_url: "/",
        scope: "/",
        display: "standalone",
        display_override: ["window-controls-overlay", "standalone"],
        orientation: "any",
        background_color: "#0a1326",
        theme_color: "#0a1326",
        categories: ["education", "photo"],
        icons: [
          { src: "/pwa-192.png", sizes: "192x192", type: "image/png", purpose: "any" },
          { src: "/pwa-512.png", sizes: "512x512", type: "image/png", purpose: "any" },
          {
            src: "/pwa-maskable-512.png",
            sizes: "512x512",
            type: "image/png",
            purpose: "maskable",
          },
        ],
      },
      workbox: {
        globPatterns: ["**/*.{js,css,html,png,jpg,svg,woff2}"],
        globIgnores: ["demo/**"],
        maximumFileSizeToCacheInBytes: 4 * 1024 * 1024,
        navigateFallback: "/index.html",
        navigateFallbackDenylist: [/^\/api\//, /^\/ws\//, /^\/actuator\//],
        cleanupOutdatedCaches: true,
        runtimeCaching: [
          {
            urlPattern: ({ url }) => url.pathname.startsWith("/demo/"),
            handler: "CacheFirst",
            options: {
              cacheName: "demo-images",
              expiration: { maxEntries: 200, maxAgeSeconds: 30 * 86400 },
            },
          },
          {
            urlPattern: ({ url }) => /^fonts\.(googleapis|gstatic)\.com$/.test(url.hostname),
            handler: "StaleWhileRevalidate",
            options: {
              cacheName: "google-fonts",
              expiration: { maxEntries: 30, maxAgeSeconds: 365 * 86400 },
            },
          },
        ],
      },
    }),
  ],
  resolve: {
    alias: { "~": fileURLToPath(new URL("./src", import.meta.url)) },
    dedupe: ["vue"],
  },
  server: {
    port: 5173,
    // Same origin for the SPA and the API: no CORS to configure on the backend in development. The browser's Origin
    // header is dropped because, once the host is rewritten, the backend would see a cross-origin call and refuse it.
    proxy: {
      "/api": { target: BACKEND, changeOrigin: true, configure: dropOrigin },
      "/ws": { target: BACKEND, changeOrigin: true, ws: true, configure: dropOrigin },
    },
  },
});
