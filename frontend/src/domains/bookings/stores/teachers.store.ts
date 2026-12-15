import { ref } from "vue";
import { defineStore } from "pinia";
import { useSessionReset } from "~/shared/composables/useSessionReset";
import { fetchTeacher, fetchTeachers } from "../services/bookings.service";
import type { TeacherDetailDto, TeacherSummaryDto } from "../services/bookings.service";

export const TEACHERS_PAGE_SIZE = 12;

/** The teacher directory page by page, and the profile being looked at. */
export const useTeachersStore = defineStore("teachers", () => {
  // ── State ──
  const teachers = ref<TeacherSummaryDto[]>([]);
  const teacher = ref<TeacherDetailDto | null>(null);

  // ── Actions ──
  /** Page 0 replaces the list, later pages append. Resolves to whether a further page may exist. */
  async function loadTeachers(topic: string, page: number): Promise<boolean> {
    const found = await fetchTeachers({
      topic: topic || undefined,
      page,
      size: TEACHERS_PAGE_SIZE,
    });
    teachers.value = page === 0 ? found : [...teachers.value, ...found];
    return found.length === TEACHERS_PAGE_SIZE;
  }

  async function loadTeacher(id: string): Promise<void> {
    teacher.value = null;
    teacher.value = await fetchTeacher(id);
  }

  /** Refreshes the open profile without blanking it (after a taken slot). */
  async function refreshTeacher(id: string): Promise<void> {
    teacher.value = await fetchTeacher(id);
  }

  useSessionReset(() => {
    teachers.value = [];
    teacher.value = null;
  });

  return { teachers, teacher, loadTeachers, loadTeacher, refreshTeacher };
});
