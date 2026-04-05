import { Spinner } from "@/components/ui/spinner";

export default function Loading() {
  return (
    <div className="flex min-h-svh items-center justify-center bg-[var(--color-surface)]">
      <Spinner size="lg" />
    </div>
  );
}
