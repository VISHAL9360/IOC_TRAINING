import React from 'react';
import { cn } from '@/utils/cn';

const badgeVariants = {
  default: 'bg-primary/10 text-primary border-primary/20',
  secondary: 'bg-secondary text-secondary-foreground border-border',
  success: 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 border-emerald-500/30',
  warning: 'bg-amber-500/15 text-amber-700 dark:text-amber-300 border-amber-500/30',
  danger: 'bg-rose-500/15 text-rose-700 dark:text-rose-300 border-rose-500/30',
  info: 'bg-sky-500/15 text-sky-700 dark:text-sky-300 border-sky-500/30',
  purple: 'bg-violet-500/15 text-violet-700 dark:text-violet-300 border-violet-500/30',
};

export function Badge({ className, variant = 'default', ...props }) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium whitespace-nowrap',
        badgeVariants[variant] || badgeVariants.default,
        className
      )}
      {...props}
    />
  );
}

export function StatusBadge({ status }) {
  const map = {
    NEW: { variant: 'info', label: 'New' },
    OPEN: { variant: 'info', label: 'Open' },
    ASSIGNED: { variant: 'purple', label: 'Assigned' },
    IN_PROGRESS: { variant: 'warning', label: 'In Progress' },
    ON_HOLD: { variant: 'secondary', label: 'On Hold' },
    RESOLVED: { variant: 'success', label: 'Resolved' },
    CLOSED: { variant: 'default', label: 'Closed' },
    ARCHIVED: { variant: 'secondary', label: 'Archived' },
  };
  const cfg = map[status] || { variant: 'secondary', label: status };
  return <Badge variant={cfg.variant}>{cfg.label}</Badge>;
}

export function PriorityBadge({ priority }) {
  const map = {
    CRITICAL: { variant: 'danger', label: 'Critical' },
    HIGH: { variant: 'warning', label: 'High' },
    MEDIUM: { variant: 'info', label: 'Medium' },
    LOW: { variant: 'secondary', label: 'Low' },
  };
  const cfg = map[priority] || { variant: 'secondary', label: priority };
  return <Badge variant={cfg.variant}>{cfg.label}</Badge>;
}
