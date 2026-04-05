import { type NextRequest, NextResponse } from "next/server";

const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

// Encaminha qualquer requisição para o backend Spring Boot.
// Nunca exposto ao cliente — só executa em Server Components/Route Handlers.
export async function proxyToBackend(
  request: NextRequest,
  pathSegments: string[]
): Promise<NextResponse> {
  const backendPath = `/api/v1/${pathSegments.join("/")}`;
  const url = `${BACKEND_URL}${backendPath}${request.nextUrl.search}`;

  const headers: Record<string, string> = {};

  const contentType = request.headers.get("content-type");
  if (contentType) headers["Content-Type"] = contentType;

  // Repassa cookies do browser para o backend (auth via HttpOnly cookies)
  const cookieHeader = request.headers.get("cookie");
  if (cookieHeader) headers["Cookie"] = cookieHeader;

  const hasBody = ["POST", "PUT", "PATCH"].includes(request.method);
  const body = hasBody ? await request.text() : undefined;

  try {
    const backendResponse = await fetch(url, {
      method: request.method,
      headers,
      body,
      cache: "no-store",
    });

    const text = await backendResponse.text();
    const data = text ? (JSON.parse(text) as unknown) : null;

    const next = NextResponse.json(data, { status: backendResponse.status });

    // Repassa Set-Cookie do backend para o browser
    backendResponse.headers.getSetCookie().forEach((cookie) => {
      next.headers.append("Set-Cookie", cookie);
    });

    return next;
  } catch {
    return NextResponse.json(
      { message: "Serviço backend indisponível" },
      { status: 503 }
    );
  }
}
