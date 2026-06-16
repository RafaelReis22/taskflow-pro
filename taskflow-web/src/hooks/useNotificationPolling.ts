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

export function useNotificationPolling() {
  const setUnread = useNotificationStore((s) => s.setUnread);

  const fetchUnread = useCallback(async () => {
    try {
      const res = await apiClient.get<{
        content: Notification[];
        totalElements: number;
      }>("/notifications?read=false&size=10");
      setUnread(res.data.totalElements ?? 0, res.data.content ?? []);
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
