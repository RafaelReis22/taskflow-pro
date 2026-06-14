"use client";

import { useState, useEffect } from "react";
import Link from "next/link";

export function CookieConsent() {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const accepted = localStorage.getItem("cookie_consent");
    if (!accepted) setVisible(true);
  }, []);

  const accept = () => {
    localStorage.setItem("cookie_consent", "accepted");
    setVisible(false);
  };

  const decline = () => {
    localStorage.setItem("cookie_consent", "declined");
    setVisible(false);
    if (typeof window !== "undefined" && (window as unknown as { Tawk_API?: { hideWidget?: () => void } }).Tawk_API) {
      (window as unknown as { Tawk_API: { hideWidget?: () => void } }).Tawk_API.hideWidget?.();
    }
  };

  if (!visible) return null;

  return (
    <div className="fixed bottom-0 left-0 right-0 z-50 bg-slate-900 border-t border-slate-700 p-4 md:p-6">
      <div className="max-w-7xl mx-auto flex flex-col md:flex-row items-start md:items-center gap-4">
        <div className="flex-1">
          <p className="text-sm text-slate-300">
            Usamos cookies para melhorar sua experiência e analisar o tráfego do site.
            Ao continuar, você concorda com nossa{" "}
            <Link href="/privacy" className="underline text-indigo-400 hover:text-indigo-300">
              Política de Privacidade
            </Link>{" "}
            e com a{" "}
            <Link href="/privacy#lgpd" className="underline text-indigo-400 hover:text-indigo-300">
              LGPD
            </Link>.
          </p>
        </div>
        <div className="flex gap-3 shrink-0">
          <button
            onClick={decline}
            className="px-4 py-2 text-sm text-slate-400 hover:text-white border border-slate-600 rounded-lg transition-colors"
          >
            Apenas necessários
          </button>
          <button
            onClick={accept}
            className="px-4 py-2 text-sm bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg font-medium transition-colors"
          >
            Aceitar todos
          </button>
        </div>
      </div>
    </div>
  );
}
