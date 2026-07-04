"use client";

import { createContext, useContext, useState } from "react";

interface ActivityPanelContextValue {
  open: boolean;
  toggle: () => void;
}

const ActivityPanelContext = createContext<ActivityPanelContextValue | null>(null);

export function ActivityPanelProvider({ children }: { children: React.ReactNode }) {
  const [open, setOpen] = useState(false);
  return (
    <ActivityPanelContext.Provider value={{ open, toggle: () => setOpen((v) => !v) }}>
      {children}
    </ActivityPanelContext.Provider>
  );
}

export function useActivityPanel() {
  const ctx = useContext(ActivityPanelContext);
  if (!ctx) throw new Error("useActivityPanel precisa estar dentro de ActivityPanelProvider");
  return ctx;
}
