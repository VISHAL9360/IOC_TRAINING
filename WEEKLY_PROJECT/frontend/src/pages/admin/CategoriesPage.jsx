import React, { useEffect, useState } from 'react';
import { Plus, Edit3, PowerOff, Clock } from 'lucide-react';
import { categoryApi } from '@/services/srmsApi';
import { Badge, PriorityBadge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Select, Textarea } from '@/components/ui/input';
import { Alert, Dialog, Skeleton } from '@/components/ui/feedback';
import { getErrorMessage } from '@/utils/cn';

export function CategoriesPage() {
  const [categories, setCategories] = useState([]);
  const [slaPolicies, setSlaPolicies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [catDialog, setCatDialog] = useState(false);
  const [editingCat, setEditingCat] = useState(null);
  const [catForm, setCatForm] = useState({ name: '', description: '', defaultSlaPolicyId: '', active: true });

  const [subDialogCat, setSubDialogCat] = useState(null);
  const [subForm, setSubForm] = useState({ name: '', description: '' });

  const [slaEdits, setSlaEdits] = useState({});

  const loadAll = async () => {
    setLoading(true);
    try {
      const [cats, policies] = await Promise.all([
        categoryApi.list(true),
        categoryApi.listSlaPolicies(),
      ]);
      setCategories(cats);
      setSlaPolicies(policies);
      const map = {};
      policies.forEach((p) => {
        map[p.id] = {
          responseTimeMinutes: p.responseTimeMinutes,
          resolutionTimeMinutes: p.resolutionTimeMinutes,
          active: p.active,
        };
      });
      setSlaEdits(map);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const openCreateCat = () => {
    setEditingCat(null);
    setCatForm({ name: '', description: '', defaultSlaPolicyId: '', active: true });
    setCatDialog(true);
  };

  const openEditCat = (c) => {
    setEditingCat(c);
    setCatForm({
      name: c.name,
      description: c.description || '',
      defaultSlaPolicyId: c.defaultSlaPolicyId ? String(c.defaultSlaPolicyId) : '',
      active: c.active,
    });
    setCatDialog(true);
  };

  const handleSaveCategory = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const payload = {
        name: catForm.name,
        description: catForm.description,
        active: catForm.active,
        defaultSlaPolicyId: catForm.defaultSlaPolicyId ? Number(catForm.defaultSlaPolicyId) : null,
      };
      if (editingCat) {
        await categoryApi.update(editingCat.id, payload);
        setSuccess('Category updated');
      } else {
        await categoryApi.create(payload);
        setSuccess('Category created');
      }
      setCatDialog(false);
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleDeactivate = async (id) => {
    try {
      await categoryApi.deactivate(id);
      setSuccess('Category deactivated');
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleAddSubcategory = async (e) => {
    e.preventDefault();
    try {
      await categoryApi.addSubcategory(subDialogCat.id, subForm);
      setSubDialogCat(null);
      setSubForm({ name: '', description: '' });
      setSuccess('Subcategory added');
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleSaveSla = async (policyId) => {
    setError('');
    try {
      const item = slaEdits[policyId];
      await categoryApi.updateSlaPolicy(policyId, {
        responseTimeMinutes: Number(item.responseTimeMinutes),
        resolutionTimeMinutes: Number(item.resolutionTimeMinutes),
        active: item.active,
      });
      setSuccess('SLA policy updated');
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  if (loading) {
    return <Skeleton className="h-80 w-full" />;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Categories & SLA Policies</h1>
          <p className="text-sm text-muted-foreground">
            Configure service taxonomy, subcategories, and priority-based SLA response/resolution targets
          </p>
        </div>
        <Button onClick={openCreateCat}>
          <Plus className="h-4 w-4" />
          New Category
        </Button>
      </div>

      {error && <Alert variant="error">{error}</Alert>}
      {success && <Alert variant="success">{success}</Alert>}

      {/* SLA Policies */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Clock className="h-4 w-4" />
            SLA Policy Configuration
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b text-left text-xs uppercase text-muted-foreground">
                  <th className="py-2 pr-4">Priority</th>
                  <th className="py-2 pr-4">First Response (min)</th>
                  <th className="py-2 pr-4">Resolution Target (min)</th>
                  <th className="py-2 text-right">Save</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {slaPolicies.map((p) => {
                  const edit = slaEdits[p.id] || p;
                  return (
                    <tr key={p.id}>
                      <td className="py-3 pr-4"><PriorityBadge priority={p.priority} /></td>
                      <td className="py-3 pr-4">
                        <Input
                          type="number"
                          min={1}
                          className="w-32"
                          value={edit.responseTimeMinutes}
                          onChange={(e) =>
                            setSlaEdits((prev) => ({
                              ...prev,
                              [p.id]: { ...edit, responseTimeMinutes: e.target.value },
                            }))
                          }
                        />
                      </td>
                      <td className="py-3 pr-4">
                        <Input
                          type="number"
                          min={5}
                          className="w-32"
                          value={edit.resolutionTimeMinutes}
                          onChange={(e) =>
                            setSlaEdits((prev) => ({
                              ...prev,
                              [p.id]: { ...edit, resolutionTimeMinutes: e.target.value },
                            }))
                          }
                        />
                      </td>
                      <td className="py-3 text-right">
                        <Button size="sm" variant="outline" onClick={() => handleSaveSla(p.id)}>
                          Save SLA
                        </Button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>

      {/* Categories Grid */}
      <div className="grid gap-4 md:grid-cols-2">
        {categories.map((cat) => (
          <Card key={cat.id} className={!cat.active ? 'opacity-65' : ''}>
            <CardHeader className="flex flex-row items-start justify-between gap-2">
              <div>
                <div className="flex items-center gap-2">
                  <CardTitle>{cat.name}</CardTitle>
                  <Badge variant={cat.active ? 'success' : 'secondary'}>
                    {cat.active ? 'Active' : 'Inactive'}
                  </Badge>
                </div>
                <p className="mt-1 text-xs text-muted-foreground">{cat.description || 'No description'}</p>
                {cat.defaultSlaPriority && (
                  <p className="mt-1.5 text-xs">
                    Default SLA: <PriorityBadge priority={cat.defaultSlaPriority} />
                  </p>
                )}
              </div>
              <div className="flex gap-1">
                <Button size="sm" variant="outline" onClick={() => openEditCat(cat)}>
                  <Edit3 className="h-3.5 w-3.5" />
                </Button>
                {cat.active && (
                  <Button size="sm" variant="outline" onClick={() => handleDeactivate(cat.id)}>
                    <PowerOff className="h-3.5 w-3.5 text-rose-600" />
                  </Button>
                )}
              </div>
            </CardHeader>
            <CardContent className="space-y-2 border-t pt-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase text-muted-foreground">Subcategories</span>
                <button
                  type="button"
                  onClick={() => setSubDialogCat(cat)}
                  className="text-xs font-medium text-primary hover:underline"
                >
                  + Add Subcategory
                </button>
              </div>
              <div className="flex flex-wrap gap-1.5">
                {cat.subcategories?.length ? (
                  cat.subcategories.map((s) => (
                    <Badge key={s.id} variant="secondary">{s.name}</Badge>
                  ))
                ) : (
                  <span className="text-xs text-muted-foreground">No subcategories defined</span>
                )}
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      <Dialog
        open={catDialog}
        onClose={() => setCatDialog(false)}
        title={editingCat ? 'Update Category' : 'Create Category'}
      >
        <form onSubmit={handleSaveCategory} className="space-y-4">
          <div className="space-y-1.5">
            <Label>Category Name</Label>
            <Input
              required
              value={catForm.name}
              onChange={(e) => setCatForm((f) => ({ ...f, name: e.target.value }))}
            />
          </div>
          <div className="space-y-1.5">
            <Label>Description</Label>
            <Textarea
              rows={3}
              value={catForm.description}
              onChange={(e) => setCatForm((f) => ({ ...f, description: e.target.value }))}
            />
          </div>
          <div className="space-y-1.5">
            <Label>Default SLA Policy</Label>
            <Select
              value={catForm.defaultSlaPolicyId}
              onChange={(e) => setCatForm((f) => ({ ...f, defaultSlaPolicyId: e.target.value }))}
            >
              <option value="">None (use ticket priority)</option>
              {slaPolicies.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.priority} ({p.resolutionTimeMinutes} min resolution)
                </option>
              ))}
            </Select>
          </div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setCatDialog(false)}>Cancel</Button>
            <Button type="submit">Save Category</Button>
          </div>
        </form>
      </Dialog>

      <Dialog
        open={Boolean(subDialogCat)}
        onClose={() => setSubDialogCat(null)}
        title={`Add Subcategory to ${subDialogCat?.name || ''}`}
      >
        <form onSubmit={handleAddSubcategory} className="space-y-4">
          <div className="space-y-1.5">
            <Label>Subcategory Name</Label>
            <Input
              required
              value={subForm.name}
              onChange={(e) => setSubForm((f) => ({ ...f, name: e.target.value }))}
            />
          </div>
          <div className="space-y-1.5">
            <Label>Description</Label>
            <Textarea
              rows={2}
              value={subForm.description}
              onChange={(e) => setSubForm((f) => ({ ...f, description: e.target.value }))}
            />
          </div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setSubDialogCat(null)}>Cancel</Button>
            <Button type="submit">Add Subcategory</Button>
          </div>
        </form>
      </Dialog>
    </div>
  );
}
