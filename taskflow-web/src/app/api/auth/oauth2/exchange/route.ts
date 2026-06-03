import { NextRequest, NextResponse } from "next/server";

export async function GET(request: NextRequest) {
  const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";
  const code = request.nextUrl.searchParams.get("code");

  if (!code) {
    return NextResponse.json({ error: "Missing code" }, { status: 400 });
  }

  const backendRes = await fetch(
    `${backendUrl}/api/v1/auth/oauth2/exchange?code=${encodeURIComponent(code)}`,
    { method: "GET", credentials: "include" }
  );

  const response = NextResponse.json({ ok: true }, { status: 200 });

  // Relay Set-Cookie headers from backend to browser
  const cookies = backendRes.headers.getSetCookie?.() ?? [];
  for (const cookie of cookies) {
    response.headers.append("Set-Cookie", cookie);
  }

  return response;
}
