import React from 'react';
import { Card, CardContent } from '@/components/ui/card';
import { cn } from '@/utils/cn';

export function StatCard({ title, value, subtitle, icon: Icon, tone = 'default' }) {
  const toneStyles = {
    default: 'bg-primary/10 text-primary',
    info: 'bg-sky-500/15 text-sky-600 dark:text-sky-400',
    warning: 'bg-amber-500/15 text-amber-600 dark:text-amber-400',
    success: 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400',
    danger: 'bg-rose-500/15 text-rose-600 dark:text-rose-400',
  };

  return (
    <Card className="transition-shadow hover:shadow-md">
      <CardContent className="p-5">
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-xs font-medium uppercase tracking-wider text-muted-foreground">{title}</p>
            <p className="mt-2 text-2xl font-bold tracking-tight">{value}</p>
            {subtitle && <p className="mt-1 text-xs text-muted-foreground">{subtitle}</p>}
          </div>
          {Icon && (
            <div className={cn('rounded-lg p-2.5', toneStyles[tone] || toneStyles.default)}>
              <Icon className="h-5 w-5" />
            </div>
          )}
        </div>
      </CardContent>
    </Card>
  );
}
