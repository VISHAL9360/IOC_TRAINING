import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
} from 'recharts';
import {
  Ticket,
  Clock,
  CheckCircle2,
  AlertTriangle,
  Users,
  Headset,
  ShieldCheck,
  PlusCircle,
  BarChart3,
} from 'lucide-react';
import { dashboardApi } from '@/services/srmsApi';
import { StatCard } from '@/components/StatCard';
import { SlaBadge } from '@/components/SlaBadge';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { PriorityBadge, StatusBadge } from '@/components/ui/badge';
import { Alert, Skeleton } from '@/components/ui/feedback';
import { formatDateTime, getErrorMessage } from '@/utils/cn';

const CHART_COLORS = ['#1d4ed8', '#0284c7', '#7c3aed', '#f59e0b', '#10b981', '#e11d48', '#64748b'];

export function AdminDashboard() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  const loadDashboard = async (params = {}) => {
    setLoading(true);
    setError('');
    try {
      const res = await dashboardApi.admin(params);
      setData(res);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load admin dashboard'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const applyFilter = (e) => {
    e.preventDefault();
    loadDashboard({
      fromDate: fromDate || undefined,
      toDate: toDate || undefined,
    });
  };

  const clearFilter = () => {
    setFromDate('');
    setToDate('');
    loadDashboard();
  };

  if (loading && !data) {
    return (
      <div className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-28 w-full" />
          ))}
        </div>
        <Skeleton className="h-80 w-full" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Executive Operations Dashboard</h1>
          <p className="text-sm text-muted-foreground">
            Real-time service request volume, SLA compliance, and agent performance metrics
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <form onSubmit={applyFilter} className="flex flex-wrap items-center gap-2">
            <Input
              type="date"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
              className="w-36"
              aria-label="From date"
            />
            <Input
              type="date"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
              className="w-36"
              aria-label="To date"
            />
            <Button type="submit" variant="outline" size="sm">Apply</Button>
            {(fromDate || toDate) && (
              <Button type="button" variant="ghost" size="sm" onClick={clearFilter}>Reset</Button>
            )}
          </form>
          <Link to="/requests/new">
            <Button size="sm">
              <PlusCircle className="h-4 w-4" />
              New Request
            </Button>
          </Link>
          <Link to="/admin/reports">
            <Button variant="outline" size="sm">
              <BarChart3 className="h-4 w-4" />
              Reports
            </Button>
          </Link>
        </div>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {data && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard title="Total Requests" value={data.totalRequests} icon={Ticket} tone="default" />
            <StatCard title="Open & Pending" value={data.openRequests} icon={Clock} tone="info" />
            <StatCard title="In Progress" value={data.inProgressRequests} icon={Headset} tone="warning" />
            <StatCard title="Resolved / Closed" value={data.resolvedRequests} icon={CheckCircle2} tone="success" />
            <StatCard title="Overdue Requests" value={data.overdueRequests} icon={AlertTriangle} tone="danger" />
            <StatCard title="SLA Compliance" value={`${data.slaCompliancePercent}%`} icon={ShieldCheck} tone="success" />
            <StatCard title="Total Customers" value={data.totalCustomers} icon={Users} tone="default" />
            <StatCard title="Active Agents" value={data.totalSupportAgents} icon={Headset} tone="info" />
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <Card className="lg:col-span-2">
              <CardHeader>
                <CardTitle>Requests Created vs Resolved Over Time</CardTitle>
              </CardHeader>
              <CardContent className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={data.requestsOverTime}>
                    <CartesianGrid strokeDasharray="3 3" opacity={0.2} />
                    <XAxis dataKey="date" fontSize={12} />
                    <YAxis allowDecimals={false} fontSize={12} />
                    <Tooltip />
                    <Legend />
                    <Area type="monotone" dataKey="created" name="Created" stroke="#1d4ed8" fill="#1d4ed8" fillOpacity={0.18} />
                    <Area type="monotone" dataKey="resolved" name="Resolved" stroke="#10b981" fill="#10b981" fillOpacity={0.18} />
                  </AreaChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Requests by Status</CardTitle>
              </CardHeader>
              <CardContent className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={data.requestsByStatus}
                      dataKey="value"
                      nameKey="name"
                      cx="50%"
                      cy="50%"
                      outerRadius={80}
                      label
                    >
                      {data.requestsByStatus.map((_, idx) => (
                        <Cell key={idx} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <CardTitle>Requests by Priority</CardTitle>
              </CardHeader>
              <CardContent className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data.requestsByPriority}>
                    <CartesianGrid strokeDasharray="3 3" opacity={0.2} />
                    <XAxis dataKey="name" fontSize={12} />
                    <YAxis allowDecimals={false} fontSize={12} />
                    <Tooltip />
                    <Bar dataKey="value" name="Requests" fill="#0284c7" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Requests by Category</CardTitle>
              </CardHeader>
              <CardContent className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data.requestsByCategory} layout="vertical">
                    <CartesianGrid strokeDasharray="3 3" opacity={0.2} />
                    <XAxis type="number" allowDecimals={false} fontSize={12} />
                    <YAxis dataKey="name" type="category" width={130} fontSize={11} />
                    <Tooltip />
                    <Bar dataKey="value" name="Requests" fill="#1e3a8a" radius={[0, 4, 4, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <Card className="lg:col-span-2">
              <CardHeader className="flex flex-row items-center justify-between">
                <CardTitle>Agent Workload & SLA Performance</CardTitle>
                <Link to="/admin/users" className="text-xs font-medium text-primary hover:underline">
                  Manage Agents
                </Link>
              </CardHeader>
              <CardContent>
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="border-b text-left text-xs uppercase text-muted-foreground">
                        <th className="py-2 pr-3">Agent</th>
                        <th className="py-2 pr-3">Assigned</th>
                        <th className="py-2 pr-3">Resolved</th>
                        <th className="py-2 pr-3">Overdue</th>
                        <th className="py-2 pr-3">Avg Hrs</th>
                        <th className="py-2">SLA %</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y">
                      {data.agentPerformance.map((a) => (
                        <tr key={a.agentId}>
                          <td className="py-2.5 pr-3 font-medium">{a.agentName}</td>
                          <td className="py-2.5 pr-3">{a.assignedCount}</td>
                          <td className="py-2.5 pr-3">{a.resolvedCount}</td>
                          <td className="py-2.5 pr-3 text-rose-600">{a.overdueCount}</td>
                          <td className="py-2.5 pr-3">{a.avgResolutionHours}h</td>
                          <td className="py-2.5 font-semibold">{a.slaCompliancePercent}%</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle className="flex items-center gap-2 text-rose-600 dark:text-rose-400">
                  <AlertTriangle className="h-4 w-4" />
                  Critical & Overdue Alerts
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-3">
                {data.criticalAlerts.length === 0 ? (
                  <p className="text-sm text-muted-foreground">No critical or overdue tickets right now.</p>
                ) : (
                  data.criticalAlerts.map((item) => (
                    <Link
                      key={item.id}
                      to={`/requests/${item.id}`}
                      className="block rounded-md border border-rose-500/20 bg-rose-500/5 p-3 transition-colors hover:bg-rose-500/10"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-mono text-xs font-semibold">{item.requestNumber}</span>
                        <PriorityBadge priority={item.priority} />
                      </div>
                      <p className="mt-1 line-clamp-1 text-sm font-medium">{item.title}</p>
                      <div className="mt-2 flex items-center justify-between">
                        <StatusBadge status={item.status} />
                        <SlaBadge slaDeadline={item.slaDeadline} status={item.status} />
                      </div>
                    </Link>
                  ))
                )}
              </CardContent>
            </Card>
          </div>

          <Card>
            <CardHeader className="flex flex-row items-center justify-between">
              <CardTitle>Recent Service Requests</CardTitle>
              <Link to="/requests" className="text-xs font-medium text-primary hover:underline">
                View all requests →
              </Link>
            </CardHeader>
            <CardContent>
              <div className="overflow-x-auto">
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b text-left text-xs uppercase text-muted-foreground">
                      <th className="py-2 pr-3">Number</th>
                      <th className="py-2 pr-3">Title</th>
                      <th className="py-2 pr-3">Customer</th>
                      <th className="py-2 pr-3">Priority</th>
                      <th className="py-2 pr-3">Status</th>
                      <th className="py-2 pr-3">SLA</th>
                      <th className="py-2">Created</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y">
                    {data.recentRequests.map((req) => (
                      <tr key={req.id} className="hover:bg-muted/40">
                        <td className="py-2.5 pr-3 font-mono text-xs font-semibold">
                          <Link to={`/requests/${req.id}`} className="text-primary hover:underline">
                            {req.requestNumber}
                          </Link>
                        </td>
                        <td className="py-2.5 pr-3 font-medium">{req.title}</td>
                        <td className="py-2.5 pr-3 text-muted-foreground">{req.customerName}</td>
                        <td className="py-2.5 pr-3"><PriorityBadge priority={req.priority} /></td>
                        <td className="py-2.5 pr-3"><StatusBadge status={req.status} /></td>
                        <td className="py-2.5 pr-3"><SlaBadge slaDeadline={req.slaDeadline} status={req.status} /></td>
                        <td className="py-2.5 text-xs text-muted-foreground">{formatDateTime(req.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
}
