import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  Search,
  Download,
  PlusCircle,
  ArrowUpDown,
  ChevronLeft,
  ChevronRight,
  Ticket,
} from 'lucide-react';
import { categoryApi, requestApi, userApi } from '@/services/srmsApi';
import { useAuth } from '@/context/AuthContext';
import { SlaBadge } from '@/components/SlaBadge';
import { PriorityBadge, StatusBadge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Input, Select } from '@/components/ui/input';
import { Alert, EmptyState, Skeleton } from '@/components/ui/feedback';
import { formatDateTime, getErrorMessage } from '@/utils/cn';

export function RequestListPage() {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();
  const [requestsPage, setRequestsPage] = useState(null);
  const [categories, setCategories] = useState([]);
  const [agents, setAgents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [filters, setFilters] = useState({
    search: searchParams.get('search') || '',
    status: '',
    priority: '',
    categoryId: '',
    assignedAgentId: '',
    fromDate: '',
    toDate: '',
    overdueOnly: false,
    sortBy: 'createdAt',
    sortDir: 'desc',
    page: 0,
    size: 10,
  });

  useEffect(() => {
    const q = searchParams.get('search');
    if (q !== null) {
      setFilters((prev) => ({ ...prev, search: q, page: 0 }));
    }
  }, [searchParams]);

  useEffect(() => {
    categoryApi.list().then(setCategories).catch(() => {});
    if (user?.role === 'ADMIN' || user?.role === 'SUPPORT_AGENT') {
      userApi.listAgents().then(setAgents).catch(() => {});
    }
  }, [user?.role]);

  useEffect(() => {
    let active = true;
    (async () => {
      setLoading(true);
      setError('');
      try {
        const params = {
          search: filters.search || undefined,
          status: filters.status || undefined,
          priority: filters.priority || undefined,
          categoryId: filters.categoryId || undefined,
          assignedAgentId: filters.assignedAgentId || undefined,
          fromDate: filters.fromDate || undefined,
          toDate: filters.toDate || undefined,
          overdueOnly: filters.overdueOnly || undefined,
          sortBy: filters.sortBy,
          sortDir: filters.sortDir,
          page: filters.page,
          size: filters.size,
        };
        const res = await requestApi.list(params);
        if (active) setRequestsPage(res);
      } catch (err) {
        if (active) setError(getErrorMessage(err, 'Failed to load service requests'));
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [filters]);

  const updateFilter = (key, value) => {
    setFilters((prev) => ({ ...prev, [key]: value, page: 0 }));
  };

  const toggleSort = (field) => {
    setFilters((prev) => ({
      ...prev,
      sortBy: field,
      sortDir: prev.sortBy === field && prev.sortDir === 'desc' ? 'asc' : 'desc',
      page: 0,
    }));
  };

  const handleExportCsv = async () => {
    try {
      const response = await requestApi.exportCsv({
        search: filters.search || undefined,
        status: filters.status || undefined,
        priority: filters.priority || undefined,
        categoryId: filters.categoryId || undefined,
        assignedAgentId: filters.assignedAgentId || undefined,
        fromDate: filters.fromDate || undefined,
        toDate: filters.toDate || undefined,
        overdueOnly: filters.overdueOnly || undefined,
      });
      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', 'service-requests.csv');
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to export CSV'));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Service Requests</h1>
          <p className="text-sm text-muted-foreground">
            Search, filter, track SLA deadlines, and manage service tickets
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Button variant="outline" onClick={handleExportCsv}>
            <Download className="h-4 w-4" />
            Export CSV
          </Button>
          {user?.role !== 'SUPPORT_AGENT' && (
            <Link to="/requests/new">
              <Button>
                <PlusCircle className="h-4 w-4" />
                New Request
              </Button>
            </Link>
          )}
        </div>
      </div>

      {/* Filters */}
      <Card>
        <CardContent className="grid gap-3 p-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="relative">
            <Search className="pointer-events-none absolute left-2.5 top-2.5 h-4 w-4 text-muted-foreground" />
            <Input
              value={filters.search}
              onChange={(e) => updateFilter('search', e.target.value)}
              placeholder="Search SR-2026-... or title"
              className="pl-9"
            />
          </div>

          <Select value={filters.status} onChange={(e) => updateFilter('status', e.target.value)}>
            <option value="">All Statuses</option>
            <option value="NEW">New</option>
            <option value="OPEN">Open</option>
            <option value="ASSIGNED">Assigned</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="ON_HOLD">On Hold</option>
            <option value="RESOLVED">Resolved</option>
            <option value="CLOSED">Closed</option>
          </Select>

          <Select value={filters.priority} onChange={(e) => updateFilter('priority', e.target.value)}>
            <option value="">All Priorities</option>
            <option value="CRITICAL">Critical</option>
            <option value="HIGH">High</option>
            <option value="MEDIUM">Medium</option>
            <option value="LOW">Low</option>
          </Select>

          <Select value={filters.categoryId} onChange={(e) => updateFilter('categoryId', e.target.value)}>
            <option value="">All Categories</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </Select>

          {(user?.role === 'ADMIN' || user?.role === 'SUPPORT_AGENT') && (
            <Select
              value={filters.assignedAgentId}
              onChange={(e) => updateFilter('assignedAgentId', e.target.value)}
            >
              <option value="">All Agents</option>
              <option value="0">Unassigned</option>
              {agents.map((a) => (
                <option key={a.id} value={a.id}>{a.fullName}</option>
              ))}
            </Select>
          )}

          <Input
            type="date"
            value={filters.fromDate}
            onChange={(e) => updateFilter('fromDate', e.target.value)}
            aria-label="Created from date"
          />
          <Input
            type="date"
            value={filters.toDate}
            onChange={(e) => updateFilter('toDate', e.target.value)}
            aria-label="Created to date"
          />

          <label className="flex items-center gap-2 rounded-md border px-3 py-1.5 text-sm">
            <input
              type="checkbox"
              checked={filters.overdueOnly}
              onChange={(e) => updateFilter('overdueOnly', e.target.checked)}
            />
            Overdue SLA only
          </label>
        </CardContent>
      </Card>

      {error && <Alert variant="error">{error}</Alert>}

      <Card>
        <CardContent className="p-0">
          {loading ? (
            <div className="space-y-3 p-5">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-12 w-full" />
              ))}
            </div>
          ) : !requestsPage || requestsPage.content.length === 0 ? (
            <div className="p-6">
              <EmptyState
                icon={Ticket}
                title="No matching service requests"
                description="Try clearing filters or create a new service request."
              />
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b bg-muted/40 text-left text-xs uppercase text-muted-foreground">
                      <th className="px-4 py-3">
                        <button type="button" onClick={() => toggleSort('requestNumber')} className="inline-flex items-center gap-1 font-semibold">
                          Request # <ArrowUpDown className="h-3 w-3" />
                        </button>
                      </th>
                      <th className="px-4 py-3">
                        <button type="button" onClick={() => toggleSort('title')} className="inline-flex items-center gap-1 font-semibold">
                          Title <ArrowUpDown className="h-3 w-3" />
                        </button>
                      </th>
                      <th className="px-4 py-3">Category</th>
                      <th className="px-4 py-3">
                        <button type="button" onClick={() => toggleSort('priority')} className="inline-flex items-center gap-1 font-semibold">
                          Priority <ArrowUpDown className="h-3 w-3" />
                        </button>
                      </th>
                      <th className="px-4 py-3">Status</th>
                      <th className="px-4 py-3">Assigned Agent</th>
                      <th className="px-4 py-3">
                        <button type="button" onClick={() => toggleSort('slaDeadline')} className="inline-flex items-center gap-1 font-semibold">
                          SLA <ArrowUpDown className="h-3 w-3" />
                        </button>
                      </th>
                      <th className="px-4 py-3">
                        <button type="button" onClick={() => toggleSort('createdAt')} className="inline-flex items-center gap-1 font-semibold">
                          Created <ArrowUpDown className="h-3 w-3" />
                        </button>
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y">
                    {requestsPage.content.map((req) => (
                      <tr key={req.id} className="hover:bg-muted/30">
                        <td className="px-4 py-3 font-mono text-xs font-semibold">
                          <Link to={`/requests/${req.id}`} className="text-primary hover:underline">
                            {req.requestNumber}
                          </Link>
                        </td>
                        <td className="px-4 py-3">
                          <Link to={`/requests/${req.id}`} className="font-medium hover:underline">
                            {req.title}
                          </Link>
                          <p className="text-xs text-muted-foreground">{req.customerName}</p>
                        </td>
                        <td className="px-4 py-3 text-muted-foreground">
                          {req.categoryName}
                          {req.subcategoryName && (
                            <span className="block text-xs">{req.subcategoryName}</span>
                          )}
                        </td>
                        <td className="px-4 py-3"><PriorityBadge priority={req.priority} /></td>
                        <td className="px-4 py-3"><StatusBadge status={req.status} /></td>
                        <td className="px-4 py-3 text-muted-foreground">
                          {req.assignedAgentName || <span className="italic">Unassigned</span>}
                        </td>
                        <td className="px-4 py-3"><SlaBadge slaDeadline={req.slaDeadline} status={req.status} /></td>
                        <td className="px-4 py-3 text-xs text-muted-foreground">{formatDateTime(req.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {/* Pagination */}
              <div className="flex flex-col items-center justify-between gap-3 border-t px-4 py-3 text-sm sm:flex-row">
                <p className="text-muted-foreground">
                  Showing page {requestsPage.page + 1} of {Math.max(1, requestsPage.totalPages)} ({requestsPage.totalElements} total)
                </p>
                <div className="flex items-center gap-2">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={requestsPage.page === 0}
                    onClick={() => setFilters((p) => ({ ...p, page: p.page - 1 }))}
                  >
                    <ChevronLeft className="h-4 w-4" />
                    Previous
                  </Button>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={requestsPage.last}
                    onClick={() => setFilters((p) => ({ ...p, page: p.page + 1 }))}
                  >
                    Next
                    <ChevronRight className="h-4 w-4" />
                  </Button>
                </div>
              </div>
            </>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
