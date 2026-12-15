import { apiService } from "~/shared/services/httpClient";
import { errorStatus } from "~/shared/transformers/apiError.transformer";

/** Endpoint map, private to this module and exported only so specs name the same strings. */
export const CHAT_URLS = {
  conversations: "/api/conversations",
  byCorrection: (correctionId: string) => `/api/conversations/by-correction/${correctionId}`,
  messages: (id: string) => `/api/conversations/${id}/messages`,
  read: (id: string) => `/api/conversations/${id}/read`,
} as const;

const HTTP_FORBIDDEN = 403;

export type ConversationKind = "CORRECTION" | "DIRECT";
export type MessageKind = "TEXT" | "IMAGE";

export interface MessagePhotoDto {
  id: string;
  url: string;
  expiresAt: string;
}

export interface MessageDto {
  id: string;
  conversationId: string;
  senderId: string;
  kind: MessageKind;
  body: string | null;
  /** `null` when the sender deleted the photo, and always in the conversation list's last message. */
  photo: MessagePhotoDto | null;
  createdAt: string;
}

export interface ConversationDto {
  id: string;
  kind: ConversationKind;
  correctionId: string | null;
  participants: string[];
  createdAt: string;
  /** Only in the list of chats. */
  unread: number | null;
  lastMessage: MessageDto | null;
}

export interface SendMessagePayload {
  body?: string;
  photoId?: string;
}

export async function fetchConversations(page = 0, size = 50): Promise<ConversationDto[]> {
  return (
    await apiService.get<ConversationDto[]>(CHAT_URLS.conversations, { params: { page, size } })
  ).data;
}

/**
 * A direct chat is refused (403) when neither person is on the team; the button that asks shows that inline,
 * so the interceptor must not toast it too.
 */
export async function openDirectConversation(userId: string): Promise<ConversationDto> {
  return (
    await apiService.post<ConversationDto>(
      CHAT_URLS.conversations,
      { userId },
      { skipFeedbackInterceptor: (error) => errorStatus(error) === HTTP_FORBIDDEN },
    )
  ).data;
}

export async function fetchConversationByCorrection(
  correctionId: string,
): Promise<ConversationDto> {
  return (await apiService.get<ConversationDto>(CHAT_URLS.byCorrection(correctionId))).data;
}

/** Newest first; `before` is the id of the oldest message already held. */
export async function fetchMessages(
  id: string,
  before?: string,
  size?: number,
): Promise<MessageDto[]> {
  return (await apiService.get<MessageDto[]>(CHAT_URLS.messages(id), { params: { before, size } }))
    .data;
}

export async function sendMessage(id: string, payload: SendMessagePayload): Promise<MessageDto> {
  return (await apiService.post<MessageDto>(CHAT_URLS.messages(id), payload)).data;
}

export async function markConversationRead(id: string): Promise<void> {
  await apiService.post<void>(CHAT_URLS.read(id));
}
