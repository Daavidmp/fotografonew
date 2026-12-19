import type { MessageDto, MessageKind } from "../services/chat.service";

export const MAX_MESSAGE_CHARS = 2000;

/** What a view model needs besides the DTO: who is looking, how to name people, how to translate. */
export interface ChatViewContext {
  meId: string | null;
  nameOf: (id: string) => string;
  i18n: I18nLike;
  now?: Date;
}

export interface MessageView {
  id: string;
  mine: boolean;
  kind: MessageKind;
  /** Text, or the caption of a photo; `null` when there is none. */
  text: string | null;
  photoUrl: string | null;
  photoRemoved: boolean;
  time: string;
}

export interface ComposerState {
  count: number;
  tooLong: boolean;
  canSend: boolean;
}

/** Real characters, as the backend counts them: an emoji is 1 (`String.length` would say 2 or more). */
export function countChars(text: string): number {
  return [...text].length;
}

export function composerState(text: string): ComposerState {
  const count = countChars(text);
  const tooLong = count > MAX_MESSAGE_CHARS;
  return { count, tooLong, canSend: count > 0 && text.trim().length > 0 && !tooLong };
}

/** Time for today's messages, the date for older ones. */
function formatWhen(iso: string, { i18n, now = new Date() }: ChatViewContext): string {
  const date = new Date(iso);
  const sameDay = date.toDateString() === now.toDateString();
  return i18n.d?.(date, sameDay ? "time" : "short") ?? iso;
}

export function toMessageView(dto: MessageDto, context: ChatViewContext): MessageView {
  return {
    id: dto.id,
    mine: dto.senderId === context.meId,
    kind: dto.kind,
    text: dto.body,
    photoUrl: dto.photo?.url ?? null,
    photoRemoved: dto.kind === "IMAGE" && dto.photo === null,
    time: formatWhen(dto.createdAt, context),
  };
}

/** Chronological order, one entry per message id (the sender also receives its own message by socket). */
export function mergeMessages(held: MessageDto[], incoming: MessageDto[]): MessageDto[] {
  const byId = new Map<string, MessageDto>();
  for (const message of [...held, ...incoming]) byId.set(message.id, message);
  return [...byId.values()].sort((a, b) => Date.parse(a.createdAt) - Date.parse(b.createdAt));
}
