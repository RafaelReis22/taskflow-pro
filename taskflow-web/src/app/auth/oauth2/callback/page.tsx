"use client";

import { useEffect } from "react";
import { useSearchParams, useRouter } from "next/navigation";
import { Loader2 } from "lucide-react";

export default function OAuthCallbackPage() {
  const params = useSearchParams();
  const router = useRouter();

  useEffect(() => {
    const code = params.get("code");
    if (!code) {
      router.replace("/auth/login?error=oauth");
      return;
    }

    fetch(`/api/auth/oauth2/exchange?code=${encodeURIComponent(code)}`, {
      credentials: "include",
    })
      .then((r) => {
        if (r.ok) {
          router.replace("/dashboard");
        } else {
          router.replace("/auth/login?error=oauth");
        }
      })
      .catch(() => router.replace("/auth/login?error=oauth"));
  }, [params, router]);

  return (
    <div className="flex flex-col items-center justify-center min-h-screen gap-4">
      <Loader2 className="animate-spin text-[var(--color-accent)]" size={32} />
      <p className="text-sm text-[var(--color-text-muted)]">Autenticando com Google…</p>
    </div>
  );
}
