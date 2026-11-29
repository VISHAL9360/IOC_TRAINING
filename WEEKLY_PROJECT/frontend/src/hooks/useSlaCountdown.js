import { useEffect, useState } from 'react';

export function useSlaCountdown(slaDeadline, status) {
  const [now, setNow] = useState(() => Date.now());
  const isTerminal = status === 'RESOLVED' || status === 'CLOSED' || status === 'ARCHIVED';

  useEffect(() => {
    if (!slaDeadline || isTerminal) return undefined;
    const timer = setInterval(() => setNow(Date.now()), 30000);
    return () => clearInterval(timer);
  }, [slaDeadline, isTerminal]);

  if (!slaDeadline) {
    return { label: 'No SLA', overdue: false, urgent: false };
  }

  if (isTerminal) {
    return { label: 'Completed', overdue: false, urgent: false };
  }

  const diffMs = new Date(slaDeadline).getTime() - now;
  const totalMinutes = Math.floor(Math.abs(diffMs) / 60000);
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  const formatted = hours > 0 ? `${hours}h ${minutes}m` : `${minutes}m`;

  if (diffMs < 0) {
    return { label: `Overdue by ${formatted}`, overdue: true, urgent: true };
  }
  return {
    label: `${formatted} remaining`,
    overdue: false,
    urgent: diffMs <= 60 * 60 * 1000,
  };
}
