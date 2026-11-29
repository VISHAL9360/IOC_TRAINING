import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Loader2, Paperclip, ArrowLeft } from 'lucide-react';
import { categoryApi, requestApi } from '@/services/srmsApi';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Select, Textarea } from '@/components/ui/input';
import { Alert } from '@/components/ui/feedback';
import { getErrorMessage } from '@/utils/cn';

const createSchema = z.object({
  title: z.string().min(5, 'Title must be at least 5 characters').max(200),
  description: z.string().min(10, 'Please provide at least 10 characters of detail').max(5000),
  categoryId: z.string().min(1, 'Please select a category'),
  subcategoryId: z.string().optional(),
  priority: z.enum(['LOW', 'MEDIUM', 'HIGH', 'CRITICAL']),
  location: z.string().max(180).optional(),
  additionalInfo: z.string().max(2000).optional(),
});

export function CreateRequestPage() {
  const navigate = useNavigate();
  const [categories, setCategories] = useState([]);
  const [selectedFile, setSelectedFile] = useState(null);
  const [serverError, setServerError] = useState('');

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(createSchema),
    defaultValues: {
      title: '',
      description: '',
      categoryId: '',
      subcategoryId: '',
      priority: 'MEDIUM',
      location: '',
      additionalInfo: '',
    },
  });

  useEffect(() => {
    categoryApi.list().then(setCategories).catch(() => {});
  }, []);

  const selectedCategoryId = watch('categoryId');
  const activeCategory = categories.find((c) => String(c.id) === String(selectedCategoryId));
  const subcategories = activeCategory?.subcategories?.filter((s) => s.active) || [];

  const onSubmit = async (values) => {
    setServerError('');
    try {
      const created = await requestApi.create({
        title: values.title,
        description: values.description,
        categoryId: Number(values.categoryId),
        subcategoryId: values.subcategoryId ? Number(values.subcategoryId) : null,
        priority: values.priority,
        location: values.location || null,
        additionalInfo: values.additionalInfo || null,
      });

      if (selectedFile) {
        await requestApi.uploadAttachment(created.id, selectedFile);
      }

      navigate(`/requests/${created.id}`);
    } catch (err) {
      setServerError(getErrorMessage(err, 'Failed to submit service request'));
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="sm" onClick={() => navigate(-1)}>
          <ArrowLeft className="h-4 w-4" />
          Back
        </Button>
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Submit New Service Request</h1>
          <p className="text-sm text-muted-foreground">
            Provide clear details so our support specialists can triage and resolve your issue within SLA
          </p>
        </div>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Request Details</CardTitle>
          <CardDescription>A unique request number (e.g., SR-2026-00001) will be generated upon submission.</CardDescription>
        </CardHeader>
        <CardContent>
          {serverError && <Alert variant="error" className="mb-4">{serverError}</Alert>}

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <div className="space-y-1.5">
              <Label htmlFor="title">Request Title *</Label>
              <Input
                id="title"
                placeholder="Brief summary of the issue or request"
                {...register('title')}
              />
              {errors.title && <p className="text-xs text-rose-600">{errors.title.message}</p>}
            </div>

            <div className="grid gap-4 sm:grid-cols-3">
              <div className="space-y-1.5">
                <Label htmlFor="categoryId">Category *</Label>
                <Select
                  id="categoryId"
                  {...register('categoryId')}
                  onChange={(e) => {
                    setValue('categoryId', e.target.value, { shouldValidate: true });
                    setValue('subcategoryId', '');
                    const cat = categories.find((c) => String(c.id) === e.target.value);
                    if (cat?.defaultSlaPriority) {
                      setValue('priority', cat.defaultSlaPriority);
                    }
                  }}
                >
                  <option value="">Select category...</option>
                  {categories.map((cat) => (
                    <option key={cat.id} value={cat.id}>{cat.name}</option>
                  ))}
                </Select>
                {errors.categoryId && <p className="text-xs text-rose-600">{errors.categoryId.message}</p>}
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="subcategoryId">Subcategory</Label>
                <Select id="subcategoryId" {...register('subcategoryId')} disabled={subcategories.length === 0}>
                  <option value="">None / General</option>
                  {subcategories.map((sub) => (
                    <option key={sub.id} value={sub.id}>{sub.name}</option>
                  ))}
                </Select>
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="priority">Priority *</Label>
                <Select id="priority" {...register('priority')}>
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                  <option value="CRITICAL">Critical</option>
                </Select>
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="description">Detailed Description *</Label>
              <Textarea
                id="description"
                rows={5}
                placeholder="Describe symptoms, error messages, steps to reproduce, or business impact..."
                {...register('description')}
              />
              {errors.description && <p className="text-xs text-rose-600">{errors.description.message}</p>}
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="location">Location / Workspace (optional)</Label>
                <Input id="location" placeholder="e.g., HQ Floor 3 or Remote - Austin" {...register('location')} />
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="attachment">Supporting Attachment (max 10 MB)</Label>
                <div className="flex items-center gap-2">
                  <Input
                    id="attachment"
                    type="file"
                    onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
                    className="cursor-pointer"
                  />
                  {selectedFile && <Paperclip className="h-4 w-4 shrink-0 text-primary" />}
                </div>
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="additionalInfo">Additional Information (optional)</Label>
              <Textarea
                id="additionalInfo"
                rows={2}
                placeholder="Asset tags, browser version, approval codes, or preferred contact window..."
                {...register('additionalInfo')}
              />
            </div>

            <div className="flex justify-end gap-3 pt-2">
              <Button type="button" variant="outline" onClick={() => navigate('/requests')}>
                Cancel
              </Button>
              <Button type="submit" disabled={isSubmitting}>
                {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
                Submit Request
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
