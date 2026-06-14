import { NextRequest, NextResponse } from "next/server";

const BACKEND = process.env.BACKEND_URL ?? "http://localhost:8080";

export async function GET(req: NextRequest) {
  const q = req.nextUrl.searchParams.get("q") ?? "";
  const page = req.nextUrl.searchParams.get("page") ?? "0";
  const res = await fetch(
    `${BACKEND}/api/v1/search?q=${encodeURIComponent(q)}&page=${page}`,
    { headers: { Cookie: req.headers.get("cookie") ?? "" } }
  );
  const data = await res.json();
  return NextResponse.json(data, { status: res.status });
}
