"use client";

import { create } from "zustand";
import type { Organization, Project } from "@/lib/types";

interface OrgState {
  currentOrg: Organization | null;
  currentProject: Project | null;
  setCurrentOrg: (org: Organization | null) => void;
  setCurrentProject: (project: Project | null) => void;
}

export const useOrgStore = create<OrgState>()((set) => ({
  currentOrg: null,
  currentProject: null,
  setCurrentOrg: (org) => set({ currentOrg: org }),
  setCurrentProject: (project) => set({ currentProject: project }),
}));
