import { addDays, format } from "date-fns";
import type { Task, TaskPriority, TaskStatus } from "@/lib/types";

/** Quadro de exemplo da landing e do login. Os prazos são relativos a hoje
 * pra que "atrasada" e "concluída" apareçam sempre do jeito certo,
 * qualquer que seja o dia em que a página for vista. */

const PEOPLE = {
  rafael: { id: "s-rr", name: "Rafael Reis", email: "", avatarUrl: null },
  marina: { id: "s-ma", name: "Marina Alves", email: "", avatarUrl: null },
  diego: { id: "s-dl", name: "Diego Lopes", email: "", avatarUrl: null },
  ana: { id: "s-as", name: "Ana Souza", email: "", avatarUrl: null },
};

type Person = (typeof PEOPLE)[keyof typeof PEOPLE];

const ROWS: [string, TaskStatus, TaskPriority, Person | null, number | null][] = [
  ["Revisar contrato do provedor de pagamentos", "TODO", "HIGH", PEOPLE.marina, 3],
  ["Escrever FAQ da nova assinatura", "TODO", "LOW", null, null],
  ["Mapear eventos de analytics do onboarding", "TODO", "MEDIUM", PEOPLE.diego, 6],
  ["Tela de checkout com Pix", "IN_PROGRESS", "URGENT", PEOPLE.rafael, -1],
  ["Migrar notificações para filas", "IN_PROGRESS", "HIGH", PEOPLE.diego, 4],
  ["Novo fluxo de convite por link", "IN_REVIEW", "HIGH", PEOPLE.marina, 2],
  ["Corrigir sincronização do calendário", "IN_REVIEW", "MEDIUM", PEOPLE.ana, 1],
  ["Atualizar política de privacidade", "DONE", "LOW", PEOPLE.ana, -4],
  ["Configurar alertas no Grafana", "DONE", "MEDIUM", PEOPLE.rafael, -5],
];

export function sampleTasks(today: Date = new Date()): Task[] {
  return ROWS.map(([title, status, priority, person, dueInDays], i) => ({
    id: `sample-${i}`,
    title,
    description: null,
    status,
    priority,
    assigneeId: person?.id ?? null,
    assignee: person,
    projectId: "sample",
    organizationId: "sample",
    dueDate: dueInDays === null ? null : format(addDays(today, dueInDays), "yyyy-MM-dd"),
    position: i,
    createdAt: today.toISOString(),
    updatedAt: today.toISOString(),
  }));
}
