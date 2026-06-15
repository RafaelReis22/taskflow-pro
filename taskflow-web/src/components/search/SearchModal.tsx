"use client";

import Link from "next/link";
import { useState, useEffect } from "react";

interface TaskResult {
  id: string;
  title: string;
  projectName: string;
  status: string;
}

interface ProjectResult {
  id: string;
  name: string;
  memberCount: number;
}

interface SearchResults {
  tasks: TaskResult[];
  projects: ProjectResult[];
  total: number;
}

export function SearchModal() {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [results, setResults] = useState<SearchResults | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const handler = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key === "k") {
        e.preventDefault();
        setOpen(o => !o);
      }
      if (e.key === "Escape") setOpen(false);
    };
    window.addEventListener("keydown", handler);
    return () => window.removeEventListener("keydown", handler);
  }, []);

  useEffect(() => {
    if (!query || query.length < 2) {
      setResults(null);
      return;
    }
    const timer = setTimeout(async () => {
      setLoading(true);
      try {
        const res = await fetch(`/api/search?q=${encodeURIComponent(query)}`, {
          credentials: "include",
        });
        if (res.ok) {
          const data = await res.json() as SearchResults | { data?: SearchResults };
          setResults("data" in data && data.data ? data.data : data as SearchResults);
        }
      } finally {
        setLoading(false);
      }
    }, 300);
    return () => clearTimeout(timer);
  }, [query]);

  const taskStatusColor = (status: string) => {
    if (status === "DONE") return "bg-green-500";
    if (status === "IN_PROGRESS") return "bg-blue-500";
    return "bg-slate-300";
  };

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-start justify-center pt-[15vh] px-4"
      onClick={e => { if (e.target === e.currentTarget) { setOpen(false); setQuery(""); } }}
    >
      <div className="bg-white rounded-2xl shadow-2xl w-full max-w-xl overflow-hidden">
        <div className="flex items-center gap-3 px-4 py-3 border-b border-slate-200">
          <svg className="w-5 h-5 text-slate-400 shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
          </svg>
          <input
            autoFocus
            type="text"
            placeholder="Buscar tarefas e projetos..."
            value={query}
            onChange={e => setQuery(e.target.value)}
            className="flex-1 bg-transparent outline-none text-slate-900 placeholder:text-slate-400 text-sm"
          />
          <kbd className="hidden sm:block px-2 py-1 text-xs bg-slate-100 rounded text-slate-500">ESC</kbd>
        </div>

        <div className="max-h-96 overflow-y-auto">
          {loading && (
            <div className="py-8 text-center text-sm text-slate-400">Buscando...</div>
          )}

          {!loading && results && results.total === 0 && (
            <div className="py-8 text-center text-sm text-slate-400">
              Nenhum resultado para &ldquo;{query}&rdquo;
            </div>
          )}

          {!loading && results && results.projects.length > 0 && (
            <div className="p-2">
              <p className="text-xs font-medium text-slate-400 uppercase tracking-wider px-3 py-2">Projetos</p>
              {results.projects.map(p => (
                <Link
                  key={p.id}
                  href={`/dashboard/projects/${p.id}`}
                  onClick={() => { setOpen(false); setQuery(""); }}
                  className="flex items-center gap-3 px-3 py-2.5 rounded-xl hover:bg-slate-50 transition-colors"
                >
                  <span className="w-7 h-7 rounded-lg bg-indigo-100 flex items-center justify-center text-xs text-indigo-700 font-bold shrink-0">
                    {p.name[0]?.toUpperCase()}
                  </span>
                  <div>
                    <p className="text-sm font-medium text-slate-900">{p.name}</p>
                    <p className="text-xs text-slate-400">{p.memberCount} membros</p>
                  </div>
                </Link>
              ))}
            </div>
          )}

          {!loading && results && results.tasks.length > 0 && (
            <div className="p-2">
              <p className="text-xs font-medium text-slate-400 uppercase tracking-wider px-3 py-2">Tarefas</p>
              {results.tasks.map(t => (
                <Link
                  key={t.id}
                  href="/dashboard/projects"
                  onClick={() => { setOpen(false); setQuery(""); }}
                  className="flex items-center gap-3 px-3 py-2.5 rounded-xl hover:bg-slate-50 transition-colors"
                >
                  <span className={`w-2 h-2 rounded-full shrink-0 ${taskStatusColor(t.status)}`} />
                  <div className="min-w-0">
                    <p className="text-sm text-slate-900 truncate">{t.title}</p>
                    <p className="text-xs text-slate-400">{t.projectName}</p>
                  </div>
                </Link>
              ))}
            </div>
          )}

          {!query && (
            <div className="py-8 text-center text-sm text-slate-400">
              Digite para buscar tarefas e projetos
            </div>
          )}
        </div>

        <div className="px-4 py-2 border-t border-slate-100 flex items-center gap-4 text-xs text-slate-400">
          <span>
            <kbd className="bg-slate-100 px-1.5 py-0.5 rounded">↑↓</kbd> navegar
          </span>
          <span>
            <kbd className="bg-slate-100 px-1.5 py-0.5 rounded">↵</kbd> abrir
          </span>
          <span>
            <kbd className="bg-slate-100 px-1.5 py-0.5 rounded">Esc</kbd> fechar
          </span>
        </div>
      </div>
    </div>
  );
}
