"use client";

import { useEffect } from "react";
import { useRouter, usePathname } from "next/navigation";
import { useCurrentOrg } from "@/hooks/useCurrentOrg";

/** Manda usuários autenticados sem organização para o onboarding, em vez de
 * deixá-los num dashboard vazio e quebrado (sem org, nenhuma query funciona). */
export function OrgBootstrap() {
  const router = useRouter();
  const pathname = usePathname();
  const { hasOrganization, isLoading } = useCurrentOrg();

  useEffect(() => {
    if (!isLoading && !hasOrganization && pathname !== "/onboarding") {
      router.replace("/onboarding");
    }
  }, [isLoading, hasOrganization, pathname, router]);

  return null;
}
