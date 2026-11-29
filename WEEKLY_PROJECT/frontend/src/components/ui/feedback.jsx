import React from 'react';
import { X } from 'lucide-react';
import { cn } from '@/utils/cn';

export function Dialog({ open, onClose, title, description, children, maxWidth = 'max-w-lg' }) {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs">
      <div
        className={cn(
          'relative w-full rounded-lg border bg-card p-6 text-card-foreground shadow-xl animate-in fade-in zoom-in-95',
          maxWidth
        )}
      >
        <div className="mb-4 flex items-start justify-between gap-4">
          <div>
            {title && <h2 className="text-lg font-semibold">{title}</h2>}
            {description && <p className="mt-1 text-sm text-muted-foreground">{description}</p>}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="rounded-md p-1 text-muted-foreground hover:bg-accent hover:text-foreground"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

export function Alert({ variant = 'info', className, children }) {
  const styles = {
    info: 'border-sky-500/30 bg-sky-500/10 text-sky-900 dark:text-sky-200',
    error: 'border-rose-500/30 bg-rose-500/10 text-rose-900 dark:text-rose-200',
    success: 'border-emerald-500/30 bg-emerald-500/10 text-emerald-900 dark:text-emerald-200',
    warning: 'border-amber-500/30 bg-amber-500/10 text-amber-900 dark:text-amber-200',
  };
  return (
    <div className={cn('rounded-md border px-4 py-3 text-sm', styles[variant] || styles.info, className)}>
      {children}
    </div>
  );
}

export function Skeleton({ className }) {
  return <div className={cn('animate-pulse rounded-md bg-muted', className)} />;
}

export function EmptyState({ icon: Icon, title, description, action }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-lg border border-dashed bg-card/50 px-6 py-12 text-center">
      {Icon && (
        <div className="mb-3 rounded-full bg-muted p-3 text-muted-foreground">
          <Icon className="h-6 w-6" />
        </div>
      )}
      <h4 className="text-sm font-semibold">{title}</h4>
      {description && <p className="mt-1 max-w-sm text-sm text-muted-foreground">{description}</p>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}
