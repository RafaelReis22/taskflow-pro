"use client";

import { useUpgradeModal } from "@/components/ui/UpgradePlanModal";

export function useApiWithUpgrade() {
  const { show } = useUpgradeModal();

  async function fetchWithUpgrade(url: string, options?: RequestInit): Promise<Response> {
    const res = await fetch(url, { credentials: "include", ...options });
    if (res.status === 402) {
      const clone = res.clone();
      const data = await clone.json().catch(() => ({})) as { message?: string };
      const msg = data.message ?? "";
      if (msg.includes("projeto") || msg.includes("project")) show("projects");
      else if (msg.includes("membro") || msg.includes("member")) show("members");
      else if (msg.includes("armazenamento") || msg.includes("storage")) show("storage");
      else if (msg.includes("expirou") || msg.includes("cancelada")) show("subscription");
      else show("feature");
    }
    return res;
  }

  return { fetchWithUpgrade };
}
