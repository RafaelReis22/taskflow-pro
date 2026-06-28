"use client";

import { useState, useEffect } from "react";
import { formatDistanceToNow } from "date-fns";
import { ptBR } from "date-fns/locale";

interface ActivityEntry {
  id: string;
  action: string;
  actorName: string;
  resourceType: string;
  details: string;
  createdAt: string;
}

interface ActivityFeedProps {
  projectId: string;
}

export function ActivityFeed({ projectId }: ActivityFeedProps) {
  const [entries, setEntries] = useState<ActivityEntry[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;

    function load() {
      fetch(`/api/projects/${projectId}/activity`, { credentials: "include" })
        .then(r => r.json())
        .then((d: { data?: { content?: ActivityEntry[] } | ActivityEntry[] }) => {
          if (cancelled) return;
          if (d.data && "content" in d.data && Array.isArray(d.data.content)) {
            setEntries(d.data.content);
          } else if (Array.isArray(d.data)) {
            setEntries(d.data);
          }
        })
        .catch(() => {})
        .finally(() => { if (!cancelled) setLoading(false); });
    }

    load();
    // Sem isso, o painel só atualiza com um reload manual da página — nada
    // que acontece na mesma sessão (criar tarefa, mover card, comentar)
    // reflete aqui sem essa atualização periódica.
    const interval = setInterval(load, 15000);
    return () => { cancelled = true; clearInterval(interval); };
  }, [projectId]);

  if (loading) {
    return <div className="py-4 text-sm text-slate-400 text-center">Carregando atividade...</div>;
  }

  if (entries.length === 0) {
    return <div className="py-8 text-sm text-slate-400 text-center">Nenhuma atividade ainda.</div>;
  }

  return (
    <div className="space-y-1">
      {entries.map(entry => (
        <div key={entry.id} className="flex gap-3 py-2">
          <div className="w-7 h-7 rounded-full bg-indigo-100 flex items-center justify-center text-xs font-bold text-indigo-700 shrink-0 mt-0.5">
            {entry.actorName?.[0]?.toUpperCase() ?? "?"}
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm text-slate-700">
              <span className="font-medium">{entry.actorName}</span>{" "}
              <span className="text-slate-500">
                {entry.details || entry.action.toLowerCase().replace(/_/g, " ")}
              </span>
            </p>
            <p className="text-xs text-slate-400 mt-0.5">
              {formatDistanceToNow(new Date(entry.createdAt), {
                addSuffix: true,
                locale: ptBR,
              })}
            </p>
          </div>
        </div>
      ))}
    </div>
  );
}
