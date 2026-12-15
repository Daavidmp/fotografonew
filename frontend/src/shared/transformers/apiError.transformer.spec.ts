// @vitest-environment node
import { describe, expect, it } from "vitest";
import { errorDetail, errorStatus } from "./apiError.transformer";

describe("apiError.transformer", () => {
  it("should read the status and the backend detail of a failed request", () => {
    const error = { response: { status: 409, data: { detail: "Ya existe", title: "Conflicto" } } };

    expect(errorStatus(error)).toBe(409);
    expect(errorDetail(error)).toBe("Ya existe");
  });

  it("should fall back to the title when there is no detail", () => {
    expect(errorDetail({ response: { data: { title: "Conflicto" } } })).toBe("Conflicto");
  });

  it("should answer null for a network error, a cancellation or anything that is not a request failure", () => {
    expect(errorStatus(new Error("network"))).toBeNull();
    expect(errorDetail(new Error("network"))).toBeNull();
    expect(errorStatus(null)).toBeNull();
    expect(errorDetail(undefined)).toBeNull();
  });
});
