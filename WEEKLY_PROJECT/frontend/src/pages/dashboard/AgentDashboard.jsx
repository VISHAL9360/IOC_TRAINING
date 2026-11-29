import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Ticket,
  Clock,
  CheckCircle2,
  AlertTriangle,
  Inbox,
  Play,
  Pause,
  Hand,
} from 'lucide-react';
import { dashboardApi, requestApi } from '@/services/srmsApi';
import { useAuth } from '@/context/AuthContext';
import { StatCard } from '@/components/StatCard';
import { SlaBadge } from '@/components/SlaBadge';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Select } from '@/components/ui/input';
import { PriorityBadge, StatusBadge } from '@/components/ui/badge';
import { Alert, EmptyState, Skeleton } from '@/components/ui/feedback';
import { getErrorMessage } from '@/utils/cn';

export function AgentDashboard() {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [priorityFilter, setPriorityFilter] = useState('ALL');
  const [busyId, setBusyId] = useState(null);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await dashboardApi.agent();
      setData(res);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load agent dashboard'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleQuickStatus = async (requestId, status) => {
    setBusyId(requestId);
    try {
      await requestApi.updateStatus(requestId, { status, remarks: `Quick update to ${status}` });
      await loadData();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  const handleClaim = async (requestId) => {
    setBusyId(requestId);
    try {
      await requestApi.assign(requestId, { agentId: user.id, remarks: 'Claimed from unassigned queue' });
      await loadData();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  if (loading && !data) {
    return (
      <div className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => (
            <Skeleton key={i} className="h-28 w-full" />
          ))}
        </div>
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  const filteredTickets = (data?.assignedTickets || []).filter(
    (t) => priorityFilter === 'ALL' || t.priority === priorityFilter
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Support Agent Workspace</h1>
          <p className="text-sm text-muted-foreground">
            Manage your assigned tickets, monitor SLA countdowns, and claim unassigned items
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Select
            value={priorityFilter}
            onChange={(e) => setPriorityFilter(e.target.value)}
            className="w-44"
            aria-label="Filter by priority"
          >
            <option value="ALL">All Priorities</option>
            <option value="CRITICAL">Critical</option>
            <option value="HIGH">High</option>
            <option value="MEDIUM">Medium</option>
            <option value="LOW">Low</option>
          </Select>
          <Link to="/requests">
            <Button variant="outline">All Requests</Button>
          </Link>
        </div>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {data && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <StatCard title="My Assigned Requests" value={data.assignedRequests} icon={Ticket} tone="default" />
            <StatCard title="Unassigned Queue" value={data.unassignedWorkload} icon={Inbox} tone="info" />
            <StatCard title="Pending / On Hold" value={data.pendingRequests} icon={Clock} tone="warning" />
            <StatCard title="In Progress" value={data.inProgressRequests} icon={Play} tone="info" />
            <StatCard title="Overdue Tickets" value={data.overdueRequests} icon={AlertTriangle} tone="danger" />
            <StatCard
              title="Resolved"
              value={data.resolvedRequests}
              subtitle={`SLA Compliance: ${data.slaCompliancePercent}%`}
              icon={CheckCircle2}
              tone="success"
            />
          </div>

          <Card>
            <CardHeader>
              <CardTitle>My Assigned Tickets ({filteredTickets.length})</CardTitle>
            </CardHeader>
            <CardContent>
              {filteredTickets.length === 0 ? (
                <EmptyState
                  icon={Ticket}
                  title="No assigned tickets matching filter"
                  description="Tickets assigned to you will appear here ordered by SLA urgency."
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="border-b text-left text-xs uppercase text-muted-foreground">
                        <th className="py-2 pr-3">ID</th>
                        <th className="py-2 pr-3">Title</th>
                        <th className="py-2 pr-3">Priority</th>
                        <th className="py-2 pr-3">Status</th>
                        <th className="py-2 pr-3">SLA Countdown</th>
                        <th className="py-2 text-right">Quick Actions</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y">
                      {filteredTickets.map((t) => (
                        <tr key={t.id} className="hover:bg-muted/40">
                          <td className="py-3 pr-3 font-mono text-xs font-semibold">
                            <Link to={`/requests/${t.id}`} className="text-primary hover:underline">
                              {t.requestNumber}
                            </Link>
                          </td>
                          <td className="py-3 pr-3">
                            <Link to={`/requests/${t.id}`} className="font-medium hover:underline">
                              {t.title}
                            </Link>
                            <p className="text-xs text-muted-foreground">{t.customerName} • {t.categoryName}</p>
                          </td>
                          <td className="py-3 pr-3"><PriorityBadge priority={t.priority} /></td>
                          <td className="py-3 pr-3"><StatusBadge status={t.status} /></td>
                          <td className="py-3 pr-3"><SlaBadge slaDeadline={t.slaDeadline} status={t.status} /></td>
                          <td className="py-3 text-right">
                            <div className="flex justify-end gap-1.5">
                              {(t.status === 'ASSIGNED' || t.status === 'ON_HOLD') && (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busyId === t.id}
                                  onClick={() => handleQuickStatus(t.id, 'IN_PROGRESS')}
                                >
                                  <Play className="h-3.5 w-3.5" />
                                  Start
                                </Button>
                              )}
                              {t.status === 'IN_PROGRESS' && (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busyId === t.id}
                                  onClick={() => handleQuickStatus(t.id, 'ON_HOLD')}
                                >
                                  <Pause className="h-3.5 w-3.5" />
                                  Hold
                                </Button>
                              )}
                              <Link to={`/requests/${t.id}`}>
                                <Button size="sm">Open</Button>
                              </Link>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Unassigned Workload ({data.unassignedQueue.length})</CardTitle>
            </CardHeader>
            <CardContent>
              {data.unassignedQueue.length === 0 ? (
                <p className="text-sm text-muted-foreground">All open requests are currently assigned.</p>
              ) : (
                <div className="divide-y">
                  {data.unassignedQueue.map((item) => (
                    <div key={item.id} className="flex flex-col justify-between gap-3 py-3 sm:flex-row sm:items-center">
                      <div>
                        <div className="flex items-center gap-2">
                          <Link to={`/requests/${item.id}`} className="font-mono text-xs font-semibold text-primary hover:underline">
                            {item.requestNumber}
                          </Link>
                          <PriorityBadge priority={item.priority} />
                          <SlaBadge slaDeadline={item.slaDeadline} status={item.status} />
                        </div>
                        <p className="mt-1 text-sm font-medium">{item.title}</p>
                        <p className="text-xs text-muted-foreground">{item.categoryName} • Submitted by {item.customerName}</p>
                      </div>
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busyId === item.id}
                        onClick={() => handleClaim(item.id)}
                      >
                        <Hand className="h-4 w-4" />
                        Claim Ticket
                      </Button>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
}
