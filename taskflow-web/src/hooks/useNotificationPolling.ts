"use client";

import { useEffect, useCallback } from "react";
import { create } from "zustand";
import { apiClient } from "@/lib/api/axios";
import type { Notification } from "@/lib/types";

interface NotificationState {
  unreadCount: number;
  items: Notification[];
  setUnread: (count: number, items: Notification[]) => void;
}

export const useNotificationStore = create<NotificationState>()((set) => ({
  unreadCount: 0,
  items: [],
  setUnread: (count, items) => set({ unreadCount: count, items }),
}));

const POLL_INTERVAL_MS = 30_000;
const MAX_ITEMS = 10;

export function useNotificationPolling() {
  const setUnread = useNotificationStore((s) => s.setUnread);

  // GET /notifications não pagina nem aceita "read"/"size" como query
  // params (o controller não declara @RequestParam nenhum e sempre
  // devolve a lista inteira do usuário dentro do envelope padrão
  // {success, data, timestamp} — nunca {content, totalElements}). A
  // versão anterior lia res.data.content/res.data.totalElements
  // diretamente, que são sempre undefined, então o contador de não
  // lidas ficava travado em 0 e o badge do sidebar nunca aparecia,
  // mesmo com notificações não lidas de verdade. A contagem correta
  // vem do endpoint dedicado /notifications/unread-count; os itens
  // não lidos são derivados filtrando a lista completa no cliente.
  const fetchUnread = useCallback(async () => {
    try {
      const [countRes, listRes] = await Promise.all([
        apiClient.get<{ data: { count: number } }>("/notifications/unread-count"),
        apiClient.get<{ data: Notification[] }>("/notifications"),
      ]);
      const unreadItems = (listRes.data.data ?? [])
        .filter((n) => !n.read)
        .slice(0, MAX_ITEMS);
      setUnread(countRes.data.data.count ?? 0, unreadItems);
    } catch {
      // silently ignore — polling errors should not break the UI
    }
  }, [setUnread]);

  useEffect(() => {
    void fetchUnread();
    const id = setInterval(() => void fetchUnread(), POLL_INTERVAL_MS);
    return () => clearInterval(id);
  }, [fetchUnread]);
}
