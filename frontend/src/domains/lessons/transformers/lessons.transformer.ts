import type {
  LessonDetailDto,
  LessonItemDto,
  LessonLevel,
  TopicDto,
} from "../services/lessons.service";

/** XP the backend grants for completing a lesson (its response carries no amount, README: "100 XP"). */
export const LESSON_COMPLETE_XP = 100;

const LEVELS: LessonLevel[] = ["BEGINNER", "INTERMEDIATE", "ADVANCED"];
const SECONDS_PER_MINUTE = 60;

/** `mm:ss`; the minutes are not wrapped at 60 because a lesson can run longer than an hour. */
export function formatDuration(totalSeconds: number): string {
  const seconds = Math.max(0, Math.floor(totalSeconds));
  const minutes = Math.floor(seconds / SECONDS_PER_MINUTE);
  return `${String(minutes).padStart(2, "0")}:${String(seconds % SECONDS_PER_MINUTE).padStart(2, "0")}`;
}

export interface LessonCardView {
  id: string;
  title: string;
  description: string;
  levelLabel: string;
  durationLabel: string;
  thumbnailUrl: string | null;
  premium: boolean;
  locked: boolean;
  topics: string[];
  /** 0 to 100; 100 when completed. */
  progressPercent: number;
  completed: boolean;
  favorite: boolean;
}

export interface ChapterView {
  position: number;
  title: string;
  startSeconds: number;
  startLabel: string;
}

export interface LessonDetailView extends LessonCardView {
  videoUrl: string | null;
  chapters: ChapterView[];
  /** Where to resume; 0 when never watched or already completed. */
  resumeSeconds: number;
  publishedLabel: string;
}

export type TopicNames = Record<string, string>;

export function toTopicNames(options: OptionsCollection): TopicNames {
  return Object.fromEntries(options.map((option) => [option.id, option.label]));
}

export function toTopicOptions(topics: TopicDto[]): OptionsCollection {
  return [...topics]
    .sort((a, b) => a.sortOrder - b.sortOrder)
    .map((topic) => ({ id: topic.code, label: topic.name }));
}

export function toLevelOptions(i18n: I18nLike): OptionsCollection {
  return LEVELS.map((level) => ({ id: level, label: i18n.t(`lessons.levels.${level}`) }));
}

function progressPercent(lesson: Pick<LessonItemDto, "progress" | "durationSeconds">): number {
  const progress = lesson.progress;
  if (!progress) return 0;
  if (progress.completed) return 100;
  if (lesson.durationSeconds <= 0) return 0;
  return Math.min(100, Math.round((progress.positionSeconds / lesson.durationSeconds) * 100));
}

export function toLessonCard(
  dto: LessonItemDto | LessonDetailDto,
  i18n: I18nLike,
  topicNames: TopicNames = {},
): LessonCardView {
  return {
    id: dto.id,
    title: dto.title,
    description: dto.description,
    levelLabel: i18n.t(`lessons.levels.${dto.level}`),
    durationLabel: formatDuration(dto.durationSeconds),
    thumbnailUrl: dto.thumbnailUrl,
    premium: dto.premiumOnly,
    locked: dto.locked,
    topics: dto.topics.map((code) => topicNames[code] ?? code),
    progressPercent: progressPercent(dto),
    completed: dto.progress?.completed ?? false,
    favorite: dto.favorite,
  };
}

export function toLessonDetail(
  dto: LessonDetailDto,
  i18n: I18nLike,
  topicNames: TopicNames = {},
): LessonDetailView {
  const progress = dto.progress;
  return {
    ...toLessonCard(dto, i18n, topicNames),
    videoUrl: dto.locked ? null : dto.videoUrl,
    chapters: [...dto.chapters]
      .sort((a, b) => a.position - b.position)
      .map((chapter) => ({ ...chapter, startLabel: formatDuration(chapter.startSeconds) })),
    resumeSeconds: progress && !progress.completed ? progress.positionSeconds : 0,
    publishedLabel: dto.publishedAt && i18n.d ? i18n.d(dto.publishedAt, "long") : "",
  };
}
