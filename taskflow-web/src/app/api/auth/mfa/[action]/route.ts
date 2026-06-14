import { NextRequest, NextResponse } from "next/server";

const BACKEND = process.env.BACKEND_URL ?? "http://localhost:8080";

export async function POST(
  req: NextRequest,
  { params }: { params: Promise<{ action: string }> }
) {
  const { action } = await params;
  const body = await req.text();
  const res = await fetch(`${BACKEND}/api/v1/auth/mfa/${action}`, {
    method: "POST",
    headers: {
      "Content-Type": req.headers.get("content-type") ?? "application/json",
      Cookie: req.headers.get("cookie") ?? "",
    },
    body,
  });
  const data = await res.json();
  return NextResponse.json(data, { status: res.status });
}
