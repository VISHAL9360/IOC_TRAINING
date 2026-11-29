import React from 'react';
import { Clock, AlertTriangle, CheckCircle2 } from 'lucide-react';
import { useSlaCountdown } from '@/hooks/useSlaCountdown';
import { cn } from '@/utils/cn';

export function SlaBadge({ slaDeadline, status }) {
  const { label, overdue, urgent } = useSlaCountdown(slaDeadline, status);
  const isTerminal = status === 'RESOLVED' || status === 'CLOSED' || status === 'ARCHIVED';

  if (isTerminal) {
    return (
      <span className="inline-flex items-center gap-1 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-0.5 text-xs font-medium text-emerald-700 dark:text-emerald-300">
        <CheckCircle2 className="h-3 w-3" />
        {label}
      </span>
    );
  }

  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-xs font-medium whitespace-nowrap',
        overdue
          ? 'border-rose-500/40 bg-rose-500/15 text-rose-700 dark:text-rose-300'
          : urgent
          ? 'border-amber-500/40 bg-amber-500/15 text-amber-700 dark:text-amber-300'
          : 'border-slate-500/30 bg-slate-500/10 text-slate-700 dark:text-slate-300'
      )}
    >
      {overdue ? <AlertTriangle className="h-3 w-3" /> : <Clock className="h-3 w-3" />}
      {label}
    </span>
  );
}
