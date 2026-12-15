/**
 * Keeps the app at a fixed scale on phones, like a native app. The viewport meta already forbids zooming, but Safari
 * on iPhone ignores it for pinch gestures and still zooms on a double tap, so both are cancelled here.
 */
export function lockViewportZoom(): void {
  const cancel = (event: Event) => event.preventDefault();
  document.addEventListener("gesturestart", cancel, { passive: false });
  document.addEventListener("gesturechange", cancel, { passive: false });
  document.addEventListener(
    "touchmove",
    (event) => {
      if (event.touches.length > 1) event.preventDefault();
    },
    { passive: false },
  );
}
