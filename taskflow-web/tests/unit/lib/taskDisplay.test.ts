import { boardProgress, dueState, formatDueShort } from "@/lib/task-display";
import type { Task } from "@/lib/types";

const hoje = new Date("2026-12-03T15:00:00");

function tarefa(parcial: Partial<Task>): Task {
  return {
    id: "t",
    title: "Tarefa",
    description: null,
    status: "TODO",
    priority: "MEDIUM",
    assigneeId: "u1",
    projectId: "p",
    organizationId: "o",
    dueDate: null,
    position: 0,
    createdAt: "2026-11-01T12:00:00Z",
    updatedAt: "2026-11-01T12:00:00Z",
    assignee: null,
    ...parcial,
  };
}

describe("dueState", () => {
  it("sem prazo", () => {
    expect(dueState(tarefa({}), hoje)).toBe("none");
  });

  it("prazo de ontem está atrasado", () => {
    expect(dueState(tarefa({ dueDate: "2026-12-02" }), hoje)).toBe("late");
  });

  it("prazo de hoje ainda não está atrasado", () => {
    expect(dueState(tarefa({ dueDate: "2026-12-03" }), hoje)).toBe("upcoming");
  });

  it("concluída nunca conta como atrasada", () => {
    expect(dueState(tarefa({ dueDate: "2026-11-01", status: "DONE" }), hoje)).toBe("done");
  });
});

describe("formatDueShort", () => {
  it("formata como dia e mês abreviado sem ponto", () => {
    expect(formatDueShort("2026-12-03")).toBe("3 dez");
  });
});

describe("boardProgress", () => {
  it("conta por situação, atrasadas e sem responsável", () => {
    const p = boardProgress(
      [
        tarefa({ status: "DONE", assigneeId: null }),
        tarefa({ status: "IN_REVIEW" }),
        tarefa({ status: "IN_PROGRESS", dueDate: "2026-12-01" }),
        tarefa({ status: "TODO", assigneeId: null }),
      ],
      hoje
    );
    expect(p).toEqual({ total: 4, done: 1, review: 1, doing: 1, late: 1, unassigned: 1 });
  });
});
