// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createPinia, setActivePinia } from "pinia";
import * as service from "../services/bookings.service";
import type { TeacherSummaryDto } from "../services/bookings.service";
import { TEACHERS_PAGE_SIZE, useTeachersStore } from "./teachers.store";

vi.mock("../services/bookings.service");
vi.mock("~/shared/services/auth.service");

const page = (count: number, from = 0) =>
  Array.from(
    { length: count },
    (_, index) => ({ userId: `t${from + index}` }) as TeacherSummaryDto,
  );

describe("teachers store", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    setActivePinia(createPinia());
  });

  it("should replace the list on the first page and append on the next, saying whether more may exist", async () => {
    vi.mocked(service.fetchTeachers)
      .mockResolvedValueOnce(page(TEACHERS_PAGE_SIZE))
      .mockResolvedValueOnce(page(2, TEACHERS_PAGE_SIZE));
    const store = useTeachersStore();

    expect(await store.loadTeachers("", 0)).toBe(true);
    expect(await store.loadTeachers("", 1)).toBe(false);

    expect(store.teachers).toHaveLength(TEACHERS_PAGE_SIZE + 2);
  });

  it("should omit an empty topic from the query", async () => {
    vi.mocked(service.fetchTeachers).mockResolvedValue([]);

    await useTeachersStore().loadTeachers("", 0);

    expect(service.fetchTeachers).toHaveBeenCalledWith({
      topic: undefined,
      page: 0,
      size: TEACHERS_PAGE_SIZE,
    });
  });
});
