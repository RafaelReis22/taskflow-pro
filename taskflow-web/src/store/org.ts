"use client";

import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { Organization, Project } from "@/lib/types";

interface OrgState {
  currentOrg: Organization | null;
  currentProject: Project | null;
  setCurrentOrg: (org: Organization | null) => void;
  setCurrentProject: (project: Project | null) => void;
}

// Persistido em localStorage — sem isso, a organização "atual" era
// recalculada do zero a cada carregamento de página (useCurrentOrg sempre
// pegava o primeiro item da lista da API), então um usuário com mais de uma
// organização podia ver a organização errada depois de um F5, mesmo tendo
// selecionado a certa antes (ex: durante um checkout do Stripe).
export const useOrgStore = create<OrgState>()(
  persist(
    (set) => ({
      currentOrg: null,
      currentProject: null,
      setCurrentOrg: (org) => set({ currentOrg: org }),
      setCurrentProject: (project) => set({ currentProject: project }),
    }),
    {
      name: "taskflow-org-store",
      partialize: (state) => ({ currentOrg: state.currentOrg }),
    }
  )
);
