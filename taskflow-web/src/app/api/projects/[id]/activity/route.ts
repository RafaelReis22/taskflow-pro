import { NextRequest, NextResponse } from "next/server";

const BACKEND = process.env.BACKEND_URL ?? "http://localhost:8080";

export async function GET(
  req: NextRequest,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  const page = req.nextUrl.searchParams.get("page") ?? "0";
  const res = await fetch(
    `${BACKEND}/api/v1/projects/${id}/activity?page=${page}`,
    { headers: { Cookie: req.headers.get("cookie") ?? "" } }
  );
  const data = await res.json();
  return NextResponse.json(data, { status: res.status });
}
