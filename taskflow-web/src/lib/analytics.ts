/**
 * Wrapper fino sobre o Plausible (analytics sem cookies, sem PII, LGPD-friendly).
 * Não faz nada se NEXT_PUBLIC_PLAUSIBLE_DOMAIN não estiver configurado — seguro
 * para rodar em qualquer ambiente sem precisar de conta criada.
 */

declare global {
  interface Window {
    plausible?: (event: string, options?: { props?: Record<string, string | number | boolean> }) => void;
  }
}

export function trackEvent(event: string, props?: Record<string, string | number | boolean>): void {
  if (typeof window === "undefined" || !window.plausible) {
    return;
  }
  window.plausible(event, props ? { props } : undefined);
}
