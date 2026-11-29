import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Ticket, Clock, Loader, CheckCircle2, PlusCircle, Star } from 'lucide-react';
import { dashboardApi } from '@/services/srmsApi';
import { StatCard } from '@/components/StatCard';
import { SlaBadge } from '@/components/SlaBadge';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { PriorityBadge, StatusBadge } from '@/components/ui/badge';
import { Alert, EmptyState, Skeleton } from '@/components/ui/feedback';
import { formatDateTime, getErrorMessage } from '@/utils/cn';

export function CustomerDashboard() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    (async () => {
      try {
        const res = await dashboardApi.customer();
        setData(res);
      } catch (err) {
        setError(getErrorMessage(err, 'Failed to load dashboard'));
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-28 w-full" />
          ))}
        </div>
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">My Service Portal</h1>
          <p className="text-sm text-muted-foreground">
            Submit new service requests, monitor live progress, and share resolution feedback
          </p>
        </div>
        <Link to="/requests/new">
          <Button>
            <PlusCircle className="h-4 w-4" />
            Create New Request
          </Button>
        </Link>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {data && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard title="Total Submitted" value={data.totalSubmitted} icon={Ticket} tone="default" />
            <StatCard title="Pending Review" value={data.pendingRequests} icon={Clock} tone="info" />
            <StatCard title="In Progress" value={data.inProgressRequests} icon={Loader} tone="warning" />
            <StatCard title="Resolved" value={data.resolvedRequests} icon={CheckCircle2} tone="success" />
          </div>

          {data.pendingFeedbackRequests.length > 0 && (
            <Card className="border-amber-500/30 bg-amber-500/5">
              <CardHeader>
                <CardTitle className="flex items-center gap-2 text-base">
                  <Star className="h-4 w-4 text-amber-500" />
                  Awaiting Your Feedback
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-2">
                {data.pendingFeedbackRequests.map((req) => (
                  <div key={req.id} className="flex flex-col justify-between gap-2 rounded-md border bg-card p-3 sm:flex-row sm:items-center">
                    <div>
                      <span className="font-mono text-xs font-semibold text-primary">{req.requestNumber}</span>
                      <p className="text-sm font-medium">{req.title}</p>
                    </div>
                    <Link to={`/requests/${req.id}#feedback`}>
                      <Button size="sm" variant="outline">Rate Resolution</Button>
                    </Link>
                  </div>
                ))}
              </CardContent>
            </Card>
          )}

          <Card>
            <CardHeader className="flex flex-row items-center justify-between">
              <CardTitle>Recent Requests</CardTitle>
              <Link to="/requests" className="text-xs font-medium text-primary hover:underline">
                View all →
              </Link>
            </CardHeader>
            <CardContent>
              {data.recentRequests.length === 0 ? (
                <EmptyState
                  icon={Ticket}
                  title="No service requests yet"
                  description="Submit your first request to get assistance from our support team."
                  action={
                    <Link to="/requests/new">
                      <Button>Create Service Request</Button>
                    </Link>
                  }
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="border-b text-left text-xs uppercase text-muted-foreground">
                        <th className="py-2 pr-3">Number</th>
                        <th className="py-2 pr-3">Title</th>
                        <th className="py-2 pr-3">Category</th>
                        <th className="py-2 pr-3">Priority</th>
                        <th className="py-2 pr-3">Status</th>
                        <th className="py-2 pr-3">SLA Target</th>
                        <th className="py-2">Submitted</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y">
                      {data.recentRequests.map((req) => (
                        <tr key={req.id} className="hover:bg-muted/40">
                          <td className="py-3 pr-3 font-mono text-xs font-semibold">
                            <Link to={`/requests/${req.id}`} className="text-primary hover:underline">
                              {req.requestNumber}
                            </Link>
                          </td>
                          <td className="py-3 pr-3 font-medium">
                            <Link to={`/requests/${req.id}`} className="hover:underline">
                              {req.title}
                            </Link>
                          </td>
                          <td className="py-3 pr-3 text-muted-foreground">{req.categoryName}</td>
                          <td className="py-3 pr-3"><PriorityBadge priority={req.priority} /></td>
                          <td className="py-3 pr-3"><StatusBadge status={req.status} /></td>
                          <td className="py-3 pr-3"><SlaBadge slaDeadline={req.slaDeadline} status={req.status} /></td>
                          <td className="py-3 text-xs text-muted-foreground">{formatDateTime(req.createdAt)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
}
