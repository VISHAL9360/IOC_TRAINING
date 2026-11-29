import React, { useEffect, useState } from 'react';
import {
  ResponsiveContainer,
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
import { Download, Clock, ShieldCheck, Star, Timer } from 'lucide-react';
import { reportApi } from '@/services/srmsApi';
import { StatCard } from '@/components/StatCard';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Alert, Skeleton } from '@/components/ui/feedback';
import { getErrorMessage } from '@/utils/cn';

const COLORS = ['#1e3a8a', '#0284c7', '#7c3aed', '#10b981', '#f59e0b', '#e11d48'];

export function ReportsPage() {
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [reqReport, setReqReport] = useState(null);
  const [slaReport, setSlaReport] = useState(null);
  const [agentsReport, setAgentsReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadReports = async (params = {}) => {
    setLoading(true);
    setError('');
    try {
      const [req, sla, agents] = await Promise.all([
        reportApi.requests(params),
        reportApi.sla(params),
        reportApi.agents(params),
      ]);
      setReqReport(req);
      setSlaReport(sla);
      setAgentsReport(agents);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load analytics reports'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReports();
  }, []);

  const applyFilter = (e) => {
    e.preventDefault();
    loadReports({ fromDate: fromDate || undefined, toDate: toDate || undefined });
  };

  const handleExport = async () => {
    try {
      const res = await reportApi.exportCsv({
        fromDate: fromDate || undefined,
        toDate: toDate || undefined,
      });
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', 'srms-analytics-report.csv');
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  if (loading && !reqReport) {
    return <Skeleton className="h-96 w-full" />;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Reports & Analytics</h1>
          <p className="text-sm text-muted-foreground">
            Monthly volume, SLA compliance, first-response velocity, and customer satisfaction
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <form onSubmit={applyFilter} className="flex flex-wrap items-center gap-2">
            <Input type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} className="w-36" />
            <Input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} className="w-36" />
            <Button type="submit" variant="outline" size="sm">Filter</Button>
          </form>
          <Button size="sm" onClick={handleExport}>
            <Download className="h-4 w-4" />
            Export Report CSV
          </Button>
        </div>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {reqReport && slaReport && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard
              title="Avg Resolution Time"
              value={`${reqReport.avgResolutionHours} hrs`}
              icon={Clock}
              tone="info"
            />
            <StatCard
              title="Avg First Response"
              value={`${reqReport.avgFirstResponseMinutes} min`}
              icon={Timer}
              tone="warning"
            />
            <StatCard
              title="Overall SLA Compliance"
              value={`${slaReport.overallCompliancePercent}%`}
              subtitle={`First response SLA: ${slaReport.firstResponseCompliancePercent}%`}
              icon={ShieldCheck}
              tone="success"
            />
            <StatCard
              title="Customer Satisfaction"
              value={`${reqReport.avgCustomerRating} / 5`}
              subtitle={`${reqReport.feedbackCount} ratings submitted`}
              icon={Star}
              tone="default"
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <CardTitle>Monthly Request Volume</CardTitle>
              </CardHeader>
              <CardContent className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={reqReport.monthlyVolume}>
                    <CartesianGrid strokeDasharray="3 3" opacity={0.2} />
                    <XAxis dataKey="month" fontSize={12} />
                    <YAxis allowDecimals={false} fontSize={12} />
                    <Tooltip />
                    <Legend />
                    <Bar dataKey="total" name="Total" fill="#1e3a8a" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="resolved" name="Resolved" fill="#10b981" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="overdue" name="Overdue" fill="#e11d48" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Category Distribution</CardTitle>
              </CardHeader>
              <CardContent className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie data={reqReport.byCategory} dataKey="value" nameKey="name" outerRadius={85} label>
                      {reqReport.byCategory.map((_, i) => (
                        <Cell key={i} fill={COLORS[i % COLORS.length]} />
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
                <CardTitle>SLA Compliance by Priority</CardTitle>
              </CardHeader>
              <CardContent>
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b text-left text-xs uppercase text-muted-foreground">
                      <th className="py-2 pr-3">Priority</th>
                      <th className="py-2 pr-3">Total</th>
                      <th className="py-2 pr-3">Within SLA</th>
                      <th className="py-2 pr-3">Breached</th>
                      <th className="py-2">Compliance</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y">
                    {slaReport.byPriority.map((row) => (
                      <tr key={row.priority}>
                        <td className="py-2.5 pr-3 font-medium">{row.priority}</td>
                        <td className="py-2.5 pr-3">{row.total}</td>
                        <td className="py-2.5 pr-3 text-emerald-600">{row.withinSla}</td>
                        <td className="py-2.5 pr-3 text-rose-600">{row.breached}</td>
                        <td className="py-2.5 font-semibold">{row.compliancePercent}%</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Agent Productivity</CardTitle>
              </CardHeader>
              <CardContent>
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b text-left text-xs uppercase text-muted-foreground">
                      <th className="py-2 pr-3">Agent</th>
                      <th className="py-2 pr-3">Assigned</th>
                      <th className="py-2 pr-3">Resolved</th>
                      <th className="py-2 pr-3">Avg Hrs</th>
                      <th className="py-2">SLA %</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y">
                    {(agentsReport?.agents || []).map((a) => (
                      <tr key={a.agentId}>
                        <td className="py-2.5 pr-3 font-medium">{a.agentName}</td>
                        <td className="py-2.5 pr-3">{a.assignedCount}</td>
                        <td className="py-2.5 pr-3">{a.resolvedCount}</td>
                        <td className="py-2.5 pr-3">{a.avgResolutionHours}h</td>
                        <td className="py-2.5 font-semibold">{a.slaCompliancePercent}%</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </CardContent>
            </Card>
          </div>
        </>
      )}
    </div>
  );
}
