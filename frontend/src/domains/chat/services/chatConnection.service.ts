import { backendSocketUrl } from "~/shared/infrastructure/backendOrigin";
import type { MessageDto } from "./chat.service";

/**
 * The one module that touches `WebSocket`. The server only speaks (`message.created`); messages are sent by REST.
 * A socket is a notice, not a guarantee, so every reconnection asks the owner to catch up through REST.
 */
export interface ChatEvent {
  type: "message.created";
  conversationId: string;
  message: Omit<MessageDto, "conversationId">;
}

export interface ChatListener {
  onEvent: (event: ChatEvent) => void;
  /** The socket is back after a drop: reload what may have been missed. */
  onResync: () => void;
  /** The current access token, `null` once the session is over. Injected so a service never imports a store. */
  accessToken: () => string | null;
  /** Rotates the session; `false` when it could not be renewed. */
  refreshSession: () => Promise<boolean>;
}

const SOCKET_PATH = "/ws/chat";
const BASE_DELAY_MS = 1000;
const MAX_DELAY_MS = 30_000;
/** A page change unmounts one page before mounting the next; waiting a tick keeps the socket across it. */
const CLOSE_GRACE_MS = 0;
/** Renew a little before the token dies, so the handshake never carries one about to expire. */
const TOKEN_MARGIN_MS = 10_000;

let listener: ChatListener | null = null;
let users = 0;
let socket: WebSocket | null = null;
let attempt = 0;
let hasOpened = false;
let retryTimer: ReturnType<typeof setTimeout> | undefined;
let closeTimer: ReturnType<typeof setTimeout> | undefined;

function socketUrl(): string {
  return backendSocketUrl(SOCKET_PATH);
}

/** The access token's own `exp` (the server closes the socket when it passes); unreadable counts as expired. */
function isExpired(token: string): boolean {
  try {
    const payload = JSON.parse(
      atob(token.split(".")[1]!.replace(/-/g, "+").replace(/_/g, "/")),
    ) as { exp?: number };
    return payload.exp === undefined || payload.exp * 1000 - TOKEN_MARGIN_MS <= Date.now();
  } catch {
    return true;
  }
}

function open(token: string): void {
  const ws = new WebSocket(socketUrl(), ["bearer", token]);
  socket = ws;
  ws.onopen = () => {
    attempt = 0;
    if (hasOpened) listener?.onResync();
    hasOpened = true;
  };
  ws.onmessage = (frame) => {
    try {
      const event = JSON.parse(String(frame.data)) as ChatEvent;
      if (event.type === "message.created") listener?.onEvent(event);
    } catch {
      // A malformed frame is a notice we cannot read; REST catches up on the next load.
    }
  };
  ws.onclose = () => {
    if (socket !== ws) return;
    socket = null;
    scheduleReconnect();
  };
}

function scheduleReconnect(): void {
  if (users === 0) return;
  const delay = Math.min(MAX_DELAY_MS, BASE_DELAY_MS * 2 ** attempt);
  attempt++;
  retryTimer = setTimeout(reconnect, delay);
}

async function reconnect(): Promise<void> {
  retryTimer = undefined;
  const current = listener?.accessToken();
  if (users === 0 || !listener || !current) return;
  // Refreshing on every try would, offline, end the session (the kernel drops it when the refresh fails).
  if (isExpired(current) && !(await listener.refreshSession())) return;
  const token = listener?.accessToken();
  if (users === 0 || !token || socket) return;
  open(token);
}

/** Opens the connection (shared by every caller: it is counted) and delivers its events to `next`. */
export function connectChat(next: ChatListener): void {
  listener = next;
  users++;
  clearTimeout(closeTimer);
  if (socket || retryTimer) return;
  const token = next.accessToken();
  if (token) open(token);
}

/** Releases one caller; the socket closes, and stops reconnecting, when nobody uses it. */
export function disconnectChat(): void {
  users = Math.max(0, users - 1);
  if (users > 0) return;
  closeTimer = setTimeout(() => {
    if (users > 0) return;
    clearTimeout(retryTimer);
    retryTimer = undefined;
    const closing = socket;
    socket = null;
    closing?.close();
    listener = null;
    attempt = 0;
    hasOpened = false;
  }, CLOSE_GRACE_MS);
}
