import React from 'react';
import { useAuth } from '@/context/AuthContext';
import { AdminDashboard } from '@/pages/dashboard/AdminDashboard';
import { AgentDashboard } from '@/pages/dashboard/AgentDashboard';
import { CustomerDashboard } from '@/pages/dashboard/CustomerDashboard';

export function DashboardPage() {
  const { user } = useAuth();

  if (user?.role === 'ADMIN') return <AdminDashboard />;
  if (user?.role === 'SUPPORT_AGENT') return <AgentDashboard />;
  return <CustomerDashboard />;
}
