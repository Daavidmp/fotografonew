// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { connectChat, disconnectChat, type ChatListener } from "./chatConnection.service";

class FakeSocket {
  static instances: FakeSocket[] = [];
  onopen: (() => void) | null = null;
  onclose: (() => void) | null = null;
  onmessage: ((frame: { data: string }) => void) | null = null;
  close = vi.fn();
  constructor(
    public url: string,
    public protocols: string[],
  ) {
    FakeSocket.instances.push(this);
  }
}

const fresh = () => FakeSocket.instances.at(-1)!;
/** A JWT-shaped token whose `exp` is `seconds` from now. */
const tokenExpiringIn = (seconds: number) =>
  `h.${btoa(JSON.stringify({ exp: Math.floor(Date.now() / 1000) + seconds }))}.s`;

function makeListener(overrides: Partial<ChatListener> = {}) {
  return {
    onEvent: vi.fn(),
    onResync: vi.fn(),
    accessToken: vi.fn(() => tokenExpiringIn(600) as string | null),
    refreshSession: vi.fn(async () => true),
    ...overrides,
  };
}

describe("chatConnection", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.useFakeTimers();
    FakeSocket.instances = [];
    vi.stubGlobal("WebSocket", FakeSocket);
    vi.stubGlobal("location", { protocol: "https:", host: "app.test" });
  });

  afterEach(async () => {
    // Nobody keeps the singleton open between specs.
    for (let i = 0; i < 5; i++) disconnectChat();
    await vi.advanceTimersByTimeAsync(10);
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it("should open the socket with the token as a subprotocol and deliver events", () => {
    const listener = makeListener({ accessToken: vi.fn(() => "tok") });
    connectChat(listener);
    const event = { type: "message.created", conversationId: "c1", message: { id: "m1" } };

    fresh().onmessage?.({ data: JSON.stringify(event) });
    fresh().onmessage?.({ data: "not json" });

    expect(fresh().url).toBe("wss://app.test/ws/chat");
    expect(fresh().protocols).toEqual(["bearer", "tok"]);
    expect(listener.onEvent).toHaveBeenCalledExactlyOnceWith(event);
  });

  it("should reconnect with an exponential wait capped at 30 s and resync once it is back", async () => {
    const listener = makeListener();
    connectChat(listener);
    fresh().onopen?.();

    fresh().onclose?.();
    await vi.advanceTimersByTimeAsync(999);
    expect(FakeSocket.instances).toHaveLength(1);
    await vi.advanceTimersByTimeAsync(1);
    expect(FakeSocket.instances).toHaveLength(2);

    fresh().onclose?.(); // never opened: the wait doubles
    await vi.advanceTimersByTimeAsync(1999);
    expect(FakeSocket.instances).toHaveLength(2);
    await vi.advanceTimersByTimeAsync(1);
    expect(FakeSocket.instances).toHaveLength(3);

    for (let i = 0; i < 8; i++) {
      fresh().onclose?.();
      await vi.advanceTimersByTimeAsync(30_000);
    }
    expect(FakeSocket.instances).toHaveLength(11);

    expect(listener.onResync).not.toHaveBeenCalled();
    fresh().onopen?.();
    expect(listener.onResync).toHaveBeenCalledOnce();
  });

  it("should renew the session before reconnecting when the access token has expired", async () => {
    let token: string | null = tokenExpiringIn(-5);
    const listener = makeListener({
      accessToken: vi.fn(() => token),
      refreshSession: vi.fn(async () => {
        token = "renewed";
        return true;
      }),
    });
    connectChat(listener);
    fresh().onopen?.();

    fresh().onclose?.();
    await vi.advanceTimersByTimeAsync(1000);

    expect(listener.refreshSession).toHaveBeenCalledOnce();
    expect(fresh().protocols).toEqual(["bearer", "renewed"]);
  });

  it("should not renew a token that is still valid, a dropped network must not cost the session", async () => {
    const listener = makeListener();
    connectChat(listener);
    fresh().onclose?.();

    await vi.advanceTimersByTimeAsync(1000);

    expect(listener.refreshSession).not.toHaveBeenCalled();
    expect(FakeSocket.instances).toHaveLength(2);
  });

  it("should stop trying when the session can no longer be renewed", async () => {
    const listener = makeListener({
      accessToken: vi.fn(() => "opaque"),
      refreshSession: vi.fn(async () => false),
    });
    connectChat(listener);

    fresh().onclose?.();
    await vi.advanceTimersByTimeAsync(60_000);

    expect(FakeSocket.instances).toHaveLength(1);
  });

  it("should not reconnect after the last caller disconnects", async () => {
    connectChat(makeListener());
    const socket = fresh();

    disconnectChat();
    await vi.advanceTimersByTimeAsync(1);
    socket.onclose?.();
    await vi.advanceTimersByTimeAsync(60_000);

    expect(socket.close).toHaveBeenCalledOnce();
    expect(FakeSocket.instances).toHaveLength(1);
  });

  it("should keep one socket while another page still uses it, and across a page change", async () => {
    connectChat(makeListener());
    connectChat(makeListener());
    const socket = fresh();

    disconnectChat();
    await vi.advanceTimersByTimeAsync(1);
    expect(socket.close).not.toHaveBeenCalled();

    disconnectChat();
    connectChat(makeListener()); // the next page mounts right after the previous unmounted
    await vi.advanceTimersByTimeAsync(1);
    expect(socket.close).not.toHaveBeenCalled();
    expect(FakeSocket.instances).toHaveLength(1);
  });

  it("should open nothing when there is no session", () => {
    connectChat(makeListener({ accessToken: vi.fn(() => null) }));

    expect(FakeSocket.instances).toHaveLength(0);
  });
});
