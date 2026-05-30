/**
 * Integration tests para o BFF proxy layer (Next.js → Spring Boot).
 * Valida que o proxy encaminha requisições corretamente e repassa cookies.
 */

import { createMocks } from "node-mocks-http";
import { NextRequest } from "next/server";

const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

function makeNextRequest(
  method: string,
  path: string,
  body?: object,
  cookies?: string
): NextRequest {
  const url = `http://localhost:3000${path}`;
  const headers: Record<string, string> = {
    "content-type": "application/json",
  };
  if (cookies) headers["cookie"] = cookies;

  return new NextRequest(url, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });
}

describe("BFF Proxy — proxyToBackend", () => {
  const originalFetch = global.fetch;

  afterEach(() => {
    global.fetch = originalFetch;
  });

  it("encaminha GET e retorna JSON do backend", async () => {
    const mockResponse = { id: "1", email: "test@example.com" };

    global.fetch = jest.fn().mockResolvedValueOnce({
      status: 200,
      text: async () => JSON.stringify(mockResponse),
      headers: { getSetCookie: () => [] },
    } as unknown as Response);

    const { proxyToBackend } = await import("@/lib/bff");
    const req = makeNextRequest("GET", "/api/users/me");
    const res = await proxyToBackend(req, ["users", "me"]);

    expect(res.status).toBe(200);
    const json = await res.json();
    expect(json).toEqual(mockResponse);

    const fetchCall = (global.fetch as jest.Mock).mock.calls[0];
    expect(fetchCall[0]).toBe(`${BACKEND_URL}/api/v1/users/me`);
    expect(fetchCall[1].method).toBe("GET");
  });

  it("repassa cookie de autenticação ao backend", async () => {
    global.fetch = jest.fn().mockResolvedValueOnce({
      status: 200,
      text: async () => "{}",
      headers: { getSetCookie: () => [] },
    } as unknown as Response);

    const { proxyToBackend } = await import("@/lib/bff");
    const req = makeNextRequest("GET", "/api/projects", undefined, "access_token=test-jwt");
    await proxyToBackend(req, ["projects"]);

    const fetchCall = (global.fetch as jest.Mock).mock.calls[0];
    expect(fetchCall[1].headers["Cookie"]).toBe("access_token=test-jwt");
  });

  it("repassa Set-Cookie do backend para o browser", async () => {
    const setCookieHeader = "access_token=new-jwt; HttpOnly; Secure; SameSite=Strict";
    global.fetch = jest.fn().mockResolvedValueOnce({
      status: 200,
      text: async () => "{}",
      headers: { getSetCookie: () => [setCookieHeader] },
    } as unknown as Response);

    const { proxyToBackend } = await import("@/lib/bff");
    const req = makeNextRequest("POST", "/api/auth/login", { email: "a@b.com", password: "x" });
    const res = await proxyToBackend(req, ["auth", "login"]);

    expect(res.headers.get("Set-Cookie")).toContain("access_token=new-jwt");
  });

  it("retorna 503 quando backend está indisponível", async () => {
    global.fetch = jest.fn().mockRejectedValueOnce(new Error("Connection refused"));

    const { proxyToBackend } = await import("@/lib/bff");
    const req = makeNextRequest("GET", "/api/projects");
    const res = await proxyToBackend(req, ["projects"]);

    expect(res.status).toBe(503);
    const json = await res.json();
    expect(json.message).toMatch(/indisponível/i);
  });

  it("encaminha body em POST sem alteração", async () => {
    const body = { title: "Novo projeto", description: "Desc" };

    global.fetch = jest.fn().mockResolvedValueOnce({
      status: 201,
      text: async () => JSON.stringify({ id: "new-id", ...body }),
      headers: { getSetCookie: () => [] },
    } as unknown as Response);

    const { proxyToBackend } = await import("@/lib/bff");
    const req = makeNextRequest("POST", "/api/organizations/org-1/projects", body);
    await proxyToBackend(req, ["organizations", "org-1", "projects"]);

    const fetchCall = (global.fetch as jest.Mock).mock.calls[0];
    expect(JSON.parse(fetchCall[1].body as string)).toEqual(body);
  });
});
