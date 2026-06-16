import Link from "next/link";
import { Zap, ArrowLeft, Home } from "lucide-react";

export default function NotFound() {
  return (
    <div
      className="flex min-h-svh flex-col items-center justify-center px-6 text-center"
      style={{ background: "#0A0A0F", color: "#f1f5f9" }}
    >
      {/* Glow */}
      <div
        className="pointer-events-none absolute inset-0"
        aria-hidden="true"
        style={{
          background:
            "radial-gradient(ellipse 50% 40% at 50% 30%, oklch(56% 0.22 265 / 0.1), transparent)",
        }}
      />

      <div className="relative">
        {/* Logo */}
        <div className="mb-10 flex justify-center">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-500 shadow-lg shadow-indigo-500/30">
            <Zap className="h-5 w-5 text-white" />
          </div>
        </div>

        {/* 404 */}
        <p
          className="mb-2 font-extrabold tabular-nums"
          style={{
            fontSize: "clamp(5rem, 15vw, 9rem)",
            lineHeight: 1,
            background: "linear-gradient(135deg, oklch(70% 0.18 265), oklch(62% 0.22 295))",
            WebkitBackgroundClip: "text",
            WebkitTextFillColor: "transparent",
            backgroundClip: "text",
          }}
        >
          404
        </p>

        <h1 className="mb-3 text-2xl font-bold text-slate-100">
          Essa página não existe (ainda)
        </h1>
        <p className="mb-10 max-w-sm text-sm leading-relaxed text-slate-500">
          Parece que você encontrou um caminho que ainda não mapeamos. Não se
          preocupe — seu dashboard está intacto.
        </p>

        <div className="flex flex-col items-center gap-3 sm:flex-row sm:justify-center">
          <Link
            href="/dashboard"
            className="inline-flex items-center gap-2 rounded-xl bg-indigo-500 px-6 py-3 text-sm font-semibold text-white shadow-lg shadow-indigo-500/25 transition hover:bg-indigo-400"
          >
            <Home className="h-4 w-4" />
            Ir ao dashboard
          </Link>
          <Link
            href="/"
            className="inline-flex items-center gap-2 rounded-xl border border-slate-700 px-6 py-3 text-sm font-semibold text-slate-300 transition hover:border-slate-500 hover:text-slate-100"
          >
            <ArrowLeft className="h-4 w-4" />
            Página inicial
          </Link>
        </div>
      </div>
    </div>
  );
}
