// Public API of the `photos` domain: the two presentational pieces other domains build on.
// - PhotoPicker: choose, validate and upload a JPEG/PNG; emits the stored photo.
// - PhotoImage: paint a photo known only by its id (the temporary link is fetched and cached).
export { default as PhotoPicker } from "./components/PhotoPicker.vue";
export { default as PhotoImage } from "./components/PhotoImage.vue";
export type { UploadedPhoto } from "./transformers/photos.transformer";
