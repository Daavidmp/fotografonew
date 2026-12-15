// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiService, type ApiError } from "./httpClient";

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json" },
  });
}

describe("ApiService", () => {
  const fetchMock = vi.fn();
  let api: ApiService;

  beforeEach(() => {
    vi.clearAllMocks();
    vi.stubGlobal("fetch", fetchMock);
    api = new ApiService();
  });

  afterEach(() => vi.unstubAllGlobals());

  it("should repeat the key for an array param and skip empty values when building the query", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));

    await api.get("/api/things", {
      params: { topic: ["A", "B"], q: undefined, page: 0, empty: null },
    });

    expect(fetchMock.mock.calls[0]![0]).toBe("/api/things?topic=A&topic=B&page=0");
  });

  it("should send an object body as JSON with its content type", async () => {
    fetchMock.mockResolvedValue(jsonResponse({ ok: true }, 201));

    const response = await api.post("/api/things", { name: "x" });

    const init = fetchMock.mock.calls[0]![1] as RequestInit;
    expect(init.method).toBe("POST");
    expect(init.body).toBe('{"name":"x"}');
    expect(init.headers).toMatchObject({ "Content-Type": "application/json" });
    expect(response.status).toBe(201);
  });

  it("should send FormData untouched so the browser sets the multipart boundary", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));
    const body = new FormData();
    body.append("file", new Blob(["x"]), "a.png");

    await api.post("/api/photos", body);

    const init = fetchMock.mock.calls[0]![1] as RequestInit;
    expect(init.body).toBe(body);
    expect(init.headers).not.toHaveProperty("Content-Type");
  });

  it("should resolve a 204 with no data", async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

    expect((await api.delete("/api/things/1")).data).toBeUndefined();
  });

  it("should reject a non-2xx response with the response attached", async () => {
    fetchMock.mockResolvedValue(jsonResponse({ detail: "no" }, 409));

    const error = (await api.get("/api/things").catch((e: ApiError) => e)) as ApiError;

    expect(error.response?.status).toBe(409);
    expect(error.response?.data).toEqual({ detail: "no" });
  });

  it("should mark a dead network as ERR_NETWORK, with no response", async () => {
    fetchMock.mockRejectedValue(new TypeError("fetch failed"));

    const error = (await api.get("/api/things").catch((e: ApiError) => e)) as ApiError;

    expect(error.code).toBe("ERR_NETWORK");
    expect(error.response).toBeUndefined();
  });

  it("should keep a caller's abort recognisable as a cancellation", async () => {
    const controller = new AbortController();
    fetchMock.mockImplementation(async (_url: string, init: RequestInit) => {
      controller.abort();
      throw init.signal?.reason ?? new DOMException("aborted", "AbortError");
    });

    const error = await api
      .get("/api/things", { signal: controller.signal })
      .catch((e: unknown) => e);

    expect(api.isCancel(error)).toBe(true);
  });

  it("should let onRequest change the config before sending", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));
    api.subscribe({
      onRequest: (config) => ({ ...config, headers: { ...config.headers, "X-Test": "1" } }),
    });

    await api.get("/api/things");

    expect((fetchMock.mock.calls[0]![1] as RequestInit).headers).toMatchObject({ "X-Test": "1" });
  });

  it("should resolve with the response an onRecover interceptor returns instead of failing", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}, 401));
    const recovered = { data: "recovered", status: 200, headers: {}, config: { url: "/x" } };
    api.subscribe({ onRecover: async () => recovered });

    expect(await api.get("/api/things")).toBe(recovered);
  });

  it("should run onError and still reject when nothing recovered the request", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}, 500));
    const onError = vi.fn();
    api.subscribe({ onError });

    await expect(api.get("/api/things")).rejects.toMatchObject({ response: { status: 500 } });
    expect(onError).toHaveBeenCalledOnce();
  });

  it("should stop calling an interceptor once it is unsubscribed", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));
    const onRequest = vi.fn((config) => config);
    const unsubscribe = api.subscribe({ onRequest });
    unsubscribe();

    await api.get("/api/things");

    expect(onRequest).not.toHaveBeenCalled();
  });
});
