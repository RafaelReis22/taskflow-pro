import { NextResponse } from "next/server";

export async function GET() {
  const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";
  return NextResponse.redirect(`${backendUrl}/oauth2/authorization/google`);
}
