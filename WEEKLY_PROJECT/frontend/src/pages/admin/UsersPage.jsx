import React, { useEffect, useState } from 'react';
import {
  UserPlus,
  Search,
  Edit3,
  History,
  UserCheck,
  UserX,
  ChevronLeft,
  ChevronRight,
} from 'lucide-react';
import { userApi } from '@/services/srmsApi';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Input, Label, Select } from '@/components/ui/input';
import { Alert, Dialog, Skeleton } from '@/components/ui/feedback';
import { formatDateTime, getErrorMessage } from '@/utils/cn';

export function UsersPage() {
  const [usersPage, setUsersPage] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [form, setForm] = useState({ fullName: '', email: '', phone: '', role: 'CUSTOMER', password: '' });
  const [saving, setSaving] = useState(false);

  const [activityUser, setActivityUser] = useState(null);
  const [activityLogs, setActivityLogs] = useState([]);

  const loadUsers = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await userApi.list({
        search: search || undefined,
        role: roleFilter || undefined,
        status: statusFilter || undefined,
        page,
        size: 10,
      });
      setUsersPage(res);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadUsers();
  }, [search, roleFilter, statusFilter, page]);

  const openCreate = () => {
    setEditingUser(null);
    setForm({ fullName: '', email: '', phone: '', role: 'SUPPORT_AGENT', password: '' });
    setModalOpen(true);
  };

  const openEdit = (u) => {
    setEditingUser(u);
    setForm({ fullName: u.fullName, email: u.email, phone: u.phone || '', role: u.role, password: '' });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      if (editingUser) {
        await userApi.update(editingUser.id, {
          fullName: form.fullName,
          email: form.email,
          phone: form.phone || null,
          role: form.role,
        });
      } else {
        await userApi.create({
          fullName: form.fullName,
          email: form.email,
          phone: form.phone || null,
          role: form.role,
          password: form.password,
        });
      }
      setModalOpen(false);
      await loadUsers();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const toggleAccountStatus = async (u) => {
    const nextStatus = u.accountStatus === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await userApi.updateStatus(u.id, nextStatus);
      await loadUsers();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const openActivity = async (u) => {
    setActivityUser(u);
    try {
      const res = await userApi.getActivity(u.id, { page: 0, size: 15 });
      setActivityLogs(res.content || []);
    } catch {
      setActivityLogs([]);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">User Management</h1>
          <p className="text-sm text-muted-foreground">
            Manage administrators, support agents, and customer accounts
          </p>
        </div>
        <Button onClick={openCreate}>
          <UserPlus className="h-4 w-4" />
          Create User
        </Button>
      </div>

      <Card>
        <CardContent className="grid gap-3 p-4 sm:grid-cols-3">
          <div className="relative">
            <Search className="pointer-events-none absolute left-2.5 top-2.5 h-4 w-4 text-muted-foreground" />
            <Input
              value={search}
              onChange={(e) => { setSearch(e.target.value); setPage(0); }}
              placeholder="Search name or email..."
              className="pl-9"
            />
          </div>
          <Select value={roleFilter} onChange={(e) => { setRoleFilter(e.target.value); setPage(0); }}>
            <option value="">All Roles</option>
            <option value="ADMIN">Admin</option>
            <option value="SUPPORT_AGENT">Support Agent</option>
            <option value="CUSTOMER">Customer</option>
          </Select>
          <Select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}>
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
            <option value="LOCKED">Locked</option>
          </Select>
        </CardContent>
      </Card>

      {error && <Alert variant="error">{error}</Alert>}

      <Card>
        <CardContent className="p-0">
          {loading ? (
            <div className="space-y-3 p-5">
              {Array.from({ length: 5 }).map((_, i) => <Skeleton key={i} className="h-11 w-full" />)}
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b bg-muted/40 text-left text-xs uppercase text-muted-foreground">
                      <th className="px-4 py-3">Name</th>
                      <th className="px-4 py-3">Email</th>
                      <th className="px-4 py-3">Role</th>
                      <th className="px-4 py-3">Status</th>
                      <th className="px-4 py-3">Open Workload</th>
                      <th className="px-4 py-3 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y">
                    {(usersPage?.content || []).map((u) => (
                      <tr key={u.id} className="hover:bg-muted/30">
                        <td className="px-4 py-3 font-medium">{u.fullName}</td>
                        <td className="px-4 py-3 text-muted-foreground">{u.email}</td>
                        <td className="px-4 py-3">
                          <Badge variant={u.role === 'ADMIN' ? 'purple' : u.role === 'SUPPORT_AGENT' ? 'info' : 'secondary'}>
                            {u.role.replace('_', ' ')}
                          </Badge>
                        </td>
                        <td className="px-4 py-3">
                          <Badge variant={u.accountStatus === 'ACTIVE' ? 'success' : 'danger'}>
                            {u.accountStatus}
                          </Badge>
                        </td>
                        <td className="px-4 py-3">
                          {u.role === 'SUPPORT_AGENT' ? `${u.assignedOpenCount} tickets` : '—'}
                        </td>
                        <td className="px-4 py-3 text-right">
                          <div className="flex justify-end gap-1.5">
                            <Button variant="outline" size="sm" onClick={() => openEdit(u)}>
                              <Edit3 className="h-3.5 w-3.5" />
                            </Button>
                            <Button variant="outline" size="sm" onClick={() => openActivity(u)}>
                              <History className="h-3.5 w-3.5" />
                            </Button>
                            <Button variant="outline" size="sm" onClick={() => toggleAccountStatus(u)}>
                              {u.accountStatus === 'ACTIVE' ? (
                                <UserX className="h-3.5 w-3.5 text-rose-600" />
                              ) : (
                                <UserCheck className="h-3.5 w-3.5 text-emerald-600" />
                              )}
                            </Button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {usersPage && (
                <div className="flex items-center justify-between border-t px-4 py-3 text-sm">
                  <span className="text-muted-foreground">
                    Page {usersPage.page + 1} of {Math.max(1, usersPage.totalPages)}
                  </span>
                  <div className="flex gap-2">
                    <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                      <ChevronLeft className="h-4 w-4" /> Prev
                    </Button>
                    <Button variant="outline" size="sm" disabled={usersPage.last} onClick={() => setPage((p) => p + 1)}>
                      Next <ChevronRight className="h-4 w-4" />
                    </Button>
                  </div>
                </div>
              )}
            </>
          )}
        </CardContent>
      </Card>

      <Dialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editingUser ? 'Edit User' : 'Create User'}
      >
        <form onSubmit={handleSave} className="space-y-4">
          <div className="space-y-1.5">
            <Label>Full Name</Label>
            <Input
              required
              value={form.fullName}
              onChange={(e) => setForm((f) => ({ ...f, fullName: e.target.value }))}
            />
          </div>
          <div className="space-y-1.5">
            <Label>Email</Label>
            <Input
              required
              type="email"
              value={form.email}
              onChange={(e) => setForm((f) => ({ ...f, email: e.target.value }))}
            />
          </div>
          {!editingUser && (
            <div className="space-y-1.5">
              <Label>Temporary Password</Label>
              <Input
                required
                minLength={8}
                type="password"
                value={form.password}
                onChange={(e) => setForm((f) => ({ ...f, password: e.target.value }))}
              />
            </div>
          )}
          <div className="grid grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label>Phone</Label>
              <Input
                value={form.phone}
                onChange={(e) => setForm((f) => ({ ...f, phone: e.target.value }))}
              />
            </div>
            <div className="space-y-1.5">
              <Label>Role</Label>
              <Select
                value={form.role}
                onChange={(e) => setForm((f) => ({ ...f, role: e.target.value }))}
              >
                <option value="ADMIN">Admin</option>
                <option value="SUPPORT_AGENT">Support Agent</option>
                <option value="CUSTOMER">Customer</option>
              </Select>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" disabled={saving}>{saving ? 'Saving...' : 'Save User'}</Button>
          </div>
        </form>
      </Dialog>

      <Dialog
        open={Boolean(activityUser)}
        onClose={() => setActivityUser(null)}
        title={`Activity: ${activityUser?.fullName || ''}`}
        maxWidth="max-w-2xl"
      >
        <div className="max-h-80 divide-y overflow-y-auto text-sm">
          {activityLogs.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No recorded audit activity.</p>
          ) : (
            activityLogs.map((log) => (
              <div key={log.id} className="py-2.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono text-xs font-semibold text-primary">{log.action}</span>
                  <span className="text-xs text-muted-foreground">{formatDateTime(log.createdAt)}</span>
                </div>
                <p className="mt-0.5 text-xs text-muted-foreground">{log.details}</p>
              </div>
            ))
          )}
        </div>
      </Dialog>
    </div>
  );
}
