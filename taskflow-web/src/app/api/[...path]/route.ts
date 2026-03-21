import { type NextRequest } from "next/server";
import { proxyToBackend } from "@/lib/bff";

// Proxy genérico: /api/* → BACKEND_URL/api/v1/*
// Ex: GET /api/users/me → GET http://backend:8080/api/v1/users/me
async function handler(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> }
) {
  const { path } = await context.params;
  return proxyToBackend(request, path);
}

export const GET = handler;
export const POST = handler;
export const PUT = handler;
export const PATCH = handler;
export const DELETE = handler;
