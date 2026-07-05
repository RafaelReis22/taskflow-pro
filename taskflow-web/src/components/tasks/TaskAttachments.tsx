"use client";

import { useRef, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Paperclip, Download, Trash2, FileText, Image as ImageIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Spinner } from "@/components/ui/spinner";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { apiClient } from "@/lib/api/axios";
import { formatBytes, formatRelative, getErrorMessage } from "@/lib/utils";

interface Attachment {
  id: string;
  originalName: string;
  mimeType: string;
  sizeBytes: number;
  uploadedBy: string;
  createdAt: string;
}

const MAX_FILE_SIZE_BYTES = 50 * 1024 * 1024;
const ACCEPTED_TYPES =
  ".jpg,.jpeg,.png,.webp,.gif,.pdf,.docx,.xlsx,image/jpeg,image/png,image/webp,image/gif,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

interface TaskAttachmentsProps {
  orgId: string;
  taskId: string;
}

export function TaskAttachments({ orgId, taskId }: TaskAttachmentsProps) {
  const qc = useQueryClient();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [deleteTarget, setDeleteTarget] = useState<Attachment | null>(null);
  const [downloadingId, setDownloadingId] = useState<string | null>(null);

  const basePath = `/organizations/${orgId}/attachments/TASK/${taskId}`;
  const queryKey = ["attachments", orgId, taskId];

  const { data: attachments = [], isLoading } = useQuery({
    queryKey,
    queryFn: async () => {
      const res = await apiClient.get<{ data: Attachment[] }>(basePath);
      return res.data.data;
    },
    enabled: !!orgId && !!taskId,
  });

  const uploadMutation = useMutation({
    mutationFn: async (file: File) => {
      const formData = new FormData();
      formData.append("file", file);
      // apiClient fixa Content-Type: application/json como default em
      // todas as requisições — isso pisa na detecção automática de
      // multipart/form-data do axios pra FormData, e o backend rejeita
      // o upload achando que o corpo é JSON. Precisa ser explicitamente
      // removido aqui pro navegador computar o boundary correto.
      await apiClient.post(basePath, formData, {
        headers: { "Content-Type": undefined },
      });
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const deleteMutation = useMutation({
    mutationFn: async (attachmentId: string) => {
      await apiClient.delete(`${basePath}/${attachmentId}`);
    },
    onSuccess: () => {
      toast.success("Anexo removido");
      qc.invalidateQueries({ queryKey });
      setDeleteTarget(null);
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  function handleFileSelected(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;

    if (file.size > MAX_FILE_SIZE_BYTES) {
      toast.error(`Arquivo excede o tamanho máximo de ${formatBytes(MAX_FILE_SIZE_BYTES)}`);
      return;
    }

    uploadMutation.mutate(file);
  }

  async function handleDownload(attachment: Attachment) {
    setDownloadingId(attachment.id);
    try {
      const res = await apiClient.get(`${basePath}/${attachment.id}/download`, {
        responseType: "blob",
      });
      const url = URL.createObjectURL(res.data as Blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = attachment.originalName;
      link.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setDownloadingId(null);
    }
  }

  return (
    <section aria-label="Anexos" className="space-y-3">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-semibold text-[var(--color-text)]">
          Anexos {attachments.length > 0 && `(${attachments.length})`}
        </h3>
        <Button
          type="button"
          variant="outline"
          size="sm"
          loading={uploadMutation.isPending}
          onClick={() => fileInputRef.current?.click()}
        >
          <Paperclip className="size-3.5" />
          Anexar arquivo
        </Button>
        <input
          ref={fileInputRef}
          type="file"
          accept={ACCEPTED_TYPES}
          className="hidden"
          onChange={handleFileSelected}
        />
      </div>

      {isLoading ? (
        <div className="flex justify-center py-4">
          <Spinner size="sm" />
        </div>
      ) : attachments.length === 0 ? (
        <p className="text-sm text-[var(--color-text-muted)] py-2">
          Nenhum anexo ainda. Imagens, PDF, Word e Excel até 50 MB.
        </p>
      ) : (
        <ul className="divide-y divide-[var(--color-border)] rounded-lg border border-[var(--color-border)]">
          {attachments.map((a) => (
            <li key={a.id} className="flex items-center gap-3 px-3 py-2.5">
              {a.mimeType.startsWith("image/") ? (
                <ImageIcon className="size-4 shrink-0 text-[var(--color-text-muted)]" />
              ) : (
                <FileText className="size-4 shrink-0 text-[var(--color-text-muted)]" />
              )}
              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium text-[var(--color-text)] truncate">
                  {a.originalName}
                </p>
                <p className="text-xs text-[var(--color-text-muted)]">
                  {formatBytes(a.sizeBytes)} · {formatRelative(a.createdAt)}
                </p>
              </div>
              <button
                type="button"
                onClick={() => handleDownload(a)}
                disabled={downloadingId === a.id}
                className="text-[var(--color-text-muted)] hover:text-[var(--color-accent)] transition-colors disabled:opacity-50"
                aria-label={`Baixar ${a.originalName}`}
              >
                {downloadingId === a.id ? (
                  <Spinner size="sm" />
                ) : (
                  <Download className="size-4" />
                )}
              </button>
              <button
                type="button"
                onClick={() => setDeleteTarget(a)}
                className="text-[var(--color-text-muted)] hover:text-red-600 dark:hover:text-red-400 transition-colors"
                aria-label={`Remover ${a.originalName}`}
              >
                <Trash2 className="size-4" />
              </button>
            </li>
          ))}
        </ul>
      )}

      <ConfirmDialog
        open={!!deleteTarget}
        onOpenChange={(v) => !v && setDeleteTarget(null)}
        title="Remover anexo"
        description={
          deleteTarget
            ? `"${deleteTarget.originalName}" será removido permanentemente desta tarefa.`
            : ""
        }
        confirmLabel="Remover"
        variant="destructive"
        loading={deleteMutation.isPending}
        onConfirm={() => deleteTarget && deleteMutation.mutate(deleteTarget.id)}
      />
    </section>
  );
}
