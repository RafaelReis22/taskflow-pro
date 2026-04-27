import { render, screen } from "@testing-library/react";
import { Badge, TaskStatusBadge, TaskPriorityBadge, ProjectStatusBadge } from "@/components/ui/badge";

describe("Badge", () => {
  it("renderiza texto corretamente", () => {
    render(<Badge>Ativo</Badge>);
    expect(screen.getByText("Ativo")).toBeInTheDocument();
  });

  it("renderiza dot quando prop dot=true", () => {
    const { container } = render(<Badge dot>Com dot</Badge>);
    expect(container.querySelector(".size-1\\.5")).toBeInTheDocument();
  });

  it("não renderiza dot por padrão", () => {
    const { container } = render(<Badge>Sem dot</Badge>);
    expect(container.querySelector(".size-1\\.5")).not.toBeInTheDocument();
  });
});

describe("TaskStatusBadge", () => {
  const cases: Array<{ status: Parameters<typeof TaskStatusBadge>[0]["status"]; label: string }> = [
    { status: "TODO", label: "A fazer" },
    { status: "IN_PROGRESS", label: "Em progresso" },
    { status: "IN_REVIEW", label: "Em revisão" },
    { status: "DONE", label: "Concluído" },
  ];

  cases.forEach(({ status, label }) => {
    it(`exibe label "${label}" para status ${status}`, () => {
      render(<TaskStatusBadge status={status} />);
      expect(screen.getByText(label)).toBeInTheDocument();
    });
  });
});

describe("TaskPriorityBadge", () => {
  const cases: Array<{ priority: Parameters<typeof TaskPriorityBadge>[0]["priority"]; label: string }> = [
    { priority: "LOW", label: "Baixa" },
    { priority: "MEDIUM", label: "Média" },
    { priority: "HIGH", label: "Alta" },
    { priority: "URGENT", label: "Urgente" },
  ];

  cases.forEach(({ priority, label }) => {
    it(`exibe label "${label}" para prioridade ${priority}`, () => {
      render(<TaskPriorityBadge priority={priority} />);
      expect(screen.getByText(label)).toBeInTheDocument();
    });
  });
});

describe("ProjectStatusBadge", () => {
  it("exibe Ativo para status ACTIVE", () => {
    render(<ProjectStatusBadge status="ACTIVE" />);
    expect(screen.getByText("Ativo")).toBeInTheDocument();
  });

  it("exibe Arquivado para status ARCHIVED", () => {
    render(<ProjectStatusBadge status="ARCHIVED" />);
    expect(screen.getByText("Arquivado")).toBeInTheDocument();
  });
});
