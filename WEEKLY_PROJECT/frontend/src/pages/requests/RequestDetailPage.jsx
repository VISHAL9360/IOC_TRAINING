import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Clock,
  Download,
  Lock,
  MessageSquare,
  Paperclip,
  RotateCcw,
  Send,
  Star,
  Upload,
  CheckCircle2,
  AlertOctagon,
  Archive,
} from 'lucide-react';
import { requestApi, userApi } from '@/services/srmsApi';
import { useAuth } from '@/context/AuthContext';
import { SlaBadge } from '@/components/SlaBadge';
import { PriorityBadge, StatusBadge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Select, Textarea } from '@/components/ui/input';
import { Alert, Skeleton } from '@/components/ui/feedback';
import { formatDateTime, formatFileSize, getErrorMessage } from '@/utils/cn';

const TRANSITIONS = {
  NEW: ['OPEN', 'ASSIGNED', 'IN_PROGRESS'],
  OPEN: ['ASSIGNED', 'IN_PROGRESS', 'ON_HOLD', 'CLOSED'],
  ASSIGNED: ['OPEN', 'IN_PROGRESS', 'ON_HOLD', 'RESOLVED'],
  IN_PROGRESS: ['ON_HOLD', 'RESOLVED', 'ASSIGNED'],
  ON_HOLD: ['IN_PROGRESS', 'RESOLVED', 'ASSIGNED'],
  RESOLVED: ['CLOSED'],
  CLOSED: ['ARCHIVED'],
  ARCHIVED: [],
};

export function RequestDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();

  const [detail, setDetail] = useState(null);
  const [agents, setAgents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Form states
  const [commentText, setCommentText] = useState('');
  const [isInternalNote, setIsInternalNote] = useState(false);
  const [selectedAgentId, setSelectedAgentId] = useState('');
  const [nextStatus, setNextStatus] = useState('');
  const [statusRemarks, setStatusRemarks] = useState('');
  const [nextPriority, setNextPriority] = useState('');
  const [resolutionNotes, setResolutionNotes] = useState('');
  const [reopenReason, setReopenReason] = useState('');
  const [rating, setRating] = useState(5);
  const [feedbackComments, setFeedbackComments] = useState('');
  const [busy, setBusy] = useState(false);

  const isStaff = user?.role === 'ADMIN' || user?.role === 'SUPPORT_AGENT';
  const isAdmin = user?.role === 'ADMIN';
  const isOwner = user?.id === detail?.customerId;

  const loadDetail = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await requestApi.getById(id);
      setDetail(res);
      setSelectedAgentId(res.assignedAgentId ? String(res.assignedAgentId) : '');
      setNextPriority(res.priority);
      const allowed = TRANSITIONS[res.status] || [];
      setNextStatus(allowed[0] || '');
    } catch (err) {
      setError(getErrorMessage(err, 'Unable to load service request'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDetail();
    if (isStaff) {
      userApi.listAgents().then(setAgents).catch(() => {});
    }
  }, [id, isStaff]);

  const runAction = async (fn, successMsg) => {
    setBusy(true);
    setError('');
    setSuccess('');
    try {
      const updated = await fn();
      if (updated && updated.id) {
        setDetail(updated);
      } else {
        await loadDetail();
      }
      if (successMsg) setSuccess(successMsg);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleAddComment = async (e) => {
    e.preventDefault();
    if (!commentText.trim()) return;
    await runAction(async () => {
      await requestApi.addComment(id, { comment: commentText, internalNote: isInternalNote });
      setCommentText('');
      setIsInternalNote(false);
      return requestApi.getById(id);
    }, isInternalNote ? 'Internal note added' : 'Comment posted');
  };

  const handleUploadFile = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    await runAction(async () => {
      await requestApi.uploadAttachment(id, file);
      return requestApi.getById(id);
    }, `Uploaded ${file.name}`);
    e.target.value = '';
  };

  const handleDownloadAttachment = async (att) => {
    try {
      const res = await requestApi.downloadAttachment(id, att.id);
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', att.fileName);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to download file'));
    }
  };

  const handleSubmitFeedback = async (e) => {
    e.preventDefault();
    await runAction(async () => {
      await requestApi.submitFeedback(id, { rating: Number(rating), comments: feedbackComments });
      return requestApi.getById(id);
    }, 'Thank you! Your feedback has been recorded.');
  };

  if (loading && !detail) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-10 w-64" />
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  if (!detail) {
    return (
      <div className="space-y-4">
        <Button variant="ghost" onClick={() => navigate('/requests')}>
          <ArrowLeft className="h-4 w-4" /> Back to Requests
        </Button>
        <Alert variant="error">{error || 'Service request not found.'}</Alert>
      </div>
    );
  }

  const allowedTransitions = (TRANSITIONS[detail.status] || []).filter(
    (st) => isAdmin || st !== 'ARCHIVED'
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
        <div className="space-y-1">
          <Button variant="ghost" size="sm" onClick={() => navigate('/requests')} className="-ml-2 mb-1">
            <ArrowLeft className="h-4 w-4" />
            All Service Requests
          </Button>
          <div className="flex flex-wrap items-center gap-2.5">
            <span className="rounded bg-primary/10 px-2.5 py-1 font-mono text-sm font-bold text-primary">
              {detail.requestNumber}
            </span>
            <StatusBadge status={detail.status} />
            <PriorityBadge priority={detail.priority} />
            <SlaBadge slaDeadline={detail.slaDeadline} status={detail.status} />
            {detail.escalated && (
              <span className="inline-flex items-center gap-1 rounded-full bg-rose-600 px-2.5 py-0.5 text-xs font-semibold text-white">
                <AlertOctagon className="h-3 w-3" /> Escalated
              </span>
            )}
          </div>
          <h1 className="pt-1 text-2xl font-bold tracking-tight">{detail.title}</h1>
        </div>

        {isAdmin && detail.status !== 'ARCHIVED' && (
          <div className="flex gap-2">
            {!detail.escalated && detail.status !== 'RESOLVED' && detail.status !== 'CLOSED' && (
              <Button
                variant="outline"
                size="sm"
                disabled={busy}
                onClick={() => runAction(() => requestApi.escalate(id), 'Request escalated')}
              >
                <AlertOctagon className="h-4 w-4 text-rose-600" />
                Escalate
              </Button>
            )}
            <Button
              variant="outline"
              size="sm"
              disabled={busy}
              onClick={() =>
                runAction(async () => {
                  await requestApi.archive(id);
                  navigate('/requests');
                })
              }
            >
              <Archive className="h-4 w-4" />
              Archive
            </Button>
          </div>
        )}
      </div>

      {error && <Alert variant="error">{error}</Alert>}
      {success && <Alert variant="success">{success}</Alert>}

      <div className="grid gap-6 lg:grid-cols-3">
        {/* Left Main Column */}
        <div className="space-y-6 lg:col-span-2">
          <Card>
            <CardHeader>
              <CardTitle>Description & Context</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <p className="whitespace-pre-wrap text-sm leading-relaxed">{detail.description}</p>

              {(detail.location || detail.additionalInfo) && (
                <div className="grid gap-3 rounded-md border bg-muted/30 p-4 text-sm sm:grid-cols-2">
                  {detail.location && (
                    <div>
                      <span className="text-xs font-semibold uppercase text-muted-foreground">Location</span>
                      <p className="mt-0.5">{detail.location}</p>
                    </div>
                  )}
                  {detail.additionalInfo && (
                    <div>
                      <span className="text-xs font-semibold uppercase text-muted-foreground">Additional Info</span>
                      <p className="mt-0.5">{detail.additionalInfo}</p>
                    </div>
                  )}
                </div>
              )}

              {detail.resolutionNotes && (
                <div className="rounded-md border border-emerald-500/30 bg-emerald-500/10 p-4">
                  <p className="flex items-center gap-1.5 text-xs font-semibold uppercase text-emerald-700 dark:text-emerald-300">
                    <CheckCircle2 className="h-4 w-4" />
                    Resolution Notes
                  </p>
                  <p className="mt-1 whitespace-pre-wrap text-sm">{detail.resolutionNotes}</p>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Attachments */}
          <Card>
            <CardHeader className="flex flex-row items-center justify-between">
              <CardTitle className="flex items-center gap-2">
                <Paperclip className="h-4 w-4" />
                Attachments ({detail.attachments.length})
              </CardTitle>
              <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-md border bg-background px-3 py-1.5 text-xs font-medium hover:bg-accent">
                <Upload className="h-3.5 w-3.5" />
                Upload File
                <input type="file" className="hidden" onChange={handleUploadFile} disabled={busy} />
              </label>
            </CardHeader>
            <CardContent>
              {detail.attachments.length === 0 ? (
                <p className="text-sm text-muted-foreground">No files attached yet.</p>
              ) : (
                <div className="divide-y">
                  {detail.attachments.map((att) => (
                    <div key={att.id} className="flex items-center justify-between gap-3 py-2.5 text-sm">
                      <div>
                        <p className="font-medium">{att.fileName}</p>
                        <p className="text-xs text-muted-foreground">
                          {formatFileSize(att.fileSize)} • Uploaded by {att.uploadedByName} • {formatDateTime(att.createdAt)}
                        </p>
                      </div>
                      <Button variant="outline" size="sm" onClick={() => handleDownloadAttachment(att)}>
                        <Download className="h-3.5 w-3.5" />
                        Download
                      </Button>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>

          {/* Comments & Internal Notes */}
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <MessageSquare className="h-4 w-4" />
                Comments & Updates ({detail.comments.length})
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="space-y-3">
                {detail.comments.length === 0 ? (
                  <p className="text-sm text-muted-foreground">No comments posted yet.</p>
                ) : (
                  detail.comments.map((c) => (
                    <div
                      key={c.id}
                      className={`rounded-lg border p-3.5 ${
                        c.internalNote
                          ? 'border-amber-500/40 bg-amber-500/10'
                          : 'bg-muted/20'
                      }`}
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          <span className="text-sm font-semibold">{c.authorName}</span>
                          <span className="rounded bg-secondary px-1.5 py-0.5 text-[10px] font-medium uppercase">
                            {c.authorRole.replace('_', ' ')}
                          </span>
                          {c.internalNote && (
                            <span className="inline-flex items-center gap-1 rounded bg-amber-600 px-1.5 py-0.5 text-[10px] font-semibold uppercase text-white">
                              <Lock className="h-2.5 w-2.5" /> Internal Note
                            </span>
                          )}
                        </div>
                        <span className="text-xs text-muted-foreground">{formatDateTime(c.createdAt)}</span>
                      </div>
                      <p className="mt-2 whitespace-pre-wrap text-sm">{c.comment}</p>
                    </div>
                  ))
                )}
              </div>

              {detail.status !== 'ARCHIVED' && (
                <form onSubmit={handleAddComment} className="space-y-3 border-t pt-4">
                  <Label htmlFor="commentText">Add Comment</Label>
                  <Textarea
                    id="commentText"
                    rows={3}
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                    placeholder={
                      isInternalNote
                        ? 'Write an internal note (visible only to staff)...'
                        : 'Write a public reply...'
                    }
                  />
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    {isStaff ? (
                      <label className="flex items-center gap-2 text-sm">
                        <input
                          type="checkbox"
                          checked={isInternalNote}
                          onChange={(e) => setIsInternalNote(e.target.checked)}
                        />
                        <Lock className="h-3.5 w-3.5 text-amber-600" />
                        Internal staff note (hidden from customer)
                      </label>
                    ) : (
                      <span />
                    )}
                    <Button type="submit" disabled={busy || !commentText.trim()}>
                      <Send className="h-4 w-4" />
                      {isInternalNote ? 'Save Internal Note' : 'Post Comment'}
                    </Button>
                  </div>
                </form>
              )}
            </CardContent>
          </Card>

          {/* Customer Reopen & Feedback */}
          {(isOwner || isAdmin) && detail.eligibleForReopen && (
            <Card className="border-sky-500/30">
              <CardHeader>
                <CardTitle className="flex items-center gap-2 text-base">
                  <RotateCcw className="h-4 w-4" />
                  Need Further Assistance? Reopen Request
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-3">
                <Textarea
                  rows={2}
                  value={reopenReason}
                  onChange={(e) => setReopenReason(e.target.value)}
                  placeholder="Explain why this resolved request needs to be reopened..."
                />
                <Button
                  variant="outline"
                  disabled={busy || reopenReason.trim().length < 5}
                  onClick={() =>
                    runAction(async () => {
                      const res = await requestApi.reopen(id, { reason: reopenReason });
                      setReopenReason('');
                      return res;
                    }, 'Request reopened')
                  }
                >
                  <RotateCcw className="h-4 w-4" />
                  Reopen Service Request
                </Button>
              </CardContent>
            </Card>
          )}

          {(detail.status === 'RESOLVED' || detail.status === 'CLOSED') && (
            <Card id="feedback">
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  <Star className="h-4 w-4 text-amber-500" />
                  Customer Satisfaction Feedback
                </CardTitle>
              </CardHeader>
              <CardContent>
                {detail.feedback ? (
                  <div className="space-y-2 rounded-md border bg-muted/20 p-4">
                    <div className="flex items-center gap-1">
                      {Array.from({ length: 5 }).map((_, i) => (
                        <Star
                          key={i}
                          className={`h-4 w-4 ${
                            i < detail.feedback.rating ? 'fill-amber-400 text-amber-400' : 'text-muted-foreground'
                          }`}
                        />
                      ))}
                      <span className="ml-2 text-sm font-semibold">{detail.feedback.rating} / 5</span>
                    </div>
                    {detail.feedback.comments && <p className="text-sm">{detail.feedback.comments}</p>}
                    <p className="text-xs text-muted-foreground">
                      Submitted by {detail.feedback.customerName} on {formatDateTime(detail.feedback.createdAt)}
                    </p>
                  </div>
                ) : isOwner ? (
                  <form onSubmit={handleSubmitFeedback} className="space-y-3">
                    <div className="space-y-1.5">
                      <Label>Rating (1–5)</Label>
                      <div className="flex gap-2">
                        {[1, 2, 3, 4, 5].map((num) => (
                          <button
                            key={num}
                            type="button"
                            onClick={() => setRating(num)}
                            className={`flex items-center gap-1 rounded-md border px-3 py-1.5 text-sm font-medium ${
                              rating === num
                                ? 'border-amber-500 bg-amber-500/15 text-amber-700 dark:text-amber-300'
                                : 'hover:bg-accent'
                            }`}
                          >
                            <Star className={`h-3.5 w-3.5 ${rating >= num ? 'fill-amber-400 text-amber-400' : ''}`} />
                            {num}
                          </button>
                        ))}
                      </div>
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor="fbComments">Feedback Comments</Label>
                      <Textarea
                        id="fbComments"
                        rows={2}
                        value={feedbackComments}
                        onChange={(e) => setFeedbackComments(e.target.value)}
                        placeholder="Share how well your request was handled..."
                      />
                    </div>
                    <Button type="submit" disabled={busy}>Submit Feedback</Button>
                  </form>
                ) : (
                  <p className="text-sm text-muted-foreground">Customer has not submitted feedback yet.</p>
                )}
              </CardContent>
            </Card>
          )}
        </div>

        {/* Right Metadata & Workflow Controls */}
        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>Ticket Metadata</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3 text-sm">
              <div className="flex justify-between gap-2">
                <span className="text-muted-foreground">Requester</span>
                <span className="text-right font-medium">{detail.customerName}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-muted-foreground">Email</span>
                <span className="text-right text-xs">{detail.customerEmail}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-muted-foreground">Category</span>
                <span className="text-right font-medium">
                  {detail.categoryName}
                  {detail.subcategoryName ? ` / ${detail.subcategoryName}` : ''}
                </span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-muted-foreground">Assigned Agent</span>
                <span className="text-right font-medium">{detail.assignedAgentName || 'Unassigned'}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-muted-foreground">Created</span>
                <span className="text-right text-xs">{formatDateTime(detail.createdAt)}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-muted-foreground">Updated</span>
                <span className="text-right text-xs">{formatDateTime(detail.updatedAt)}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-muted-foreground">SLA Deadline</span>
                <span className="text-right text-xs font-medium">{formatDateTime(detail.slaDeadline)}</span>
              </div>
              {detail.firstResponseAt && (
                <div className="flex justify-between gap-2">
                  <span className="text-muted-foreground">First Response</span>
                  <span className="text-right text-xs">{formatDateTime(detail.firstResponseAt)}</span>
                </div>
              )}
              {detail.resolvedAt && (
                <div className="flex justify-between gap-2">
                  <span className="text-muted-foreground">Resolved At</span>
                  <span className="text-right text-xs">{formatDateTime(detail.resolvedAt)}</span>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Staff Workflow Controls */}
          {isStaff && detail.status !== 'ARCHIVED' && (
            <Card>
              <CardHeader>
                <CardTitle>Workflow Controls</CardTitle>
              </CardHeader>
              <CardContent className="space-y-5">
                {/* Assignment */}
                {(isAdmin || !detail.assignedAgentId) && detail.status !== 'CLOSED' && (
                  <div className="space-y-2">
                    <Label>{isAdmin ? 'Assign Support Agent' : 'Claim Unassigned Ticket'}</Label>
                    <div className="flex gap-2">
                      {isAdmin ? (
                        <Select
                          value={selectedAgentId}
                          onChange={(e) => setSelectedAgentId(e.target.value)}
                        >
                          <option value="">Select agent...</option>
                          {agents.map((a) => (
                            <option key={a.id} value={a.id}>
                              {a.fullName} ({a.assignedOpenCount} open)
                            </option>
                          ))}
                        </Select>
                      ) : (
                        <Input value={user.fullName} readOnly />
                      )}
                      <Button
                        size="sm"
                        disabled={busy || (isAdmin && !selectedAgentId)}
                        onClick={() =>
                          runAction(
                            () =>
                              requestApi.assign(id, {
                                agentId: isAdmin ? Number(selectedAgentId) : user.id,
                              }),
                            'Agent assigned'
                          )
                        }
                      >
                        {isAdmin ? 'Assign' : 'Claim'}
                      </Button>
                    </div>
                  </div>
                )}

                {/* Priority */}
                {detail.status !== 'CLOSED' && (
                  <div className="space-y-2 border-t pt-4">
                    <Label>Priority & SLA Target</Label>
                    <div className="flex gap-2">
                      <Select value={nextPriority} onChange={(e) => setNextPriority(e.target.value)}>
                        <option value="LOW">Low</option>
                        <option value="MEDIUM">Medium</option>
                        <option value="HIGH">High</option>
                        <option value="CRITICAL">Critical</option>
                      </Select>
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busy || nextPriority === detail.priority}
                        onClick={() =>
                          runAction(
                            () => requestApi.updatePriority(id, { priority: nextPriority }),
                            'Priority and SLA deadline updated'
                          )
                        }
                      >
                        Update
                      </Button>
                    </div>
                  </div>
                )}

                {/* Status Transition */}
                {allowedTransitions.length > 0 && (
                  <div className="space-y-2 border-t pt-4">
                    <Label>Update Status</Label>
                    <Select value={nextStatus} onChange={(e) => setNextStatus(e.target.value)}>
                      {allowedTransitions.map((st) => (
                        <option key={st} value={st}>{st.replace('_', ' ')}</option>
                      ))}
                    </Select>
                    <Input
                      value={statusRemarks}
                      onChange={(e) => setStatusRemarks(e.target.value)}
                      placeholder="Transition remarks (optional)"
                    />
                    <Button
                      className="w-full"
                      size="sm"
                      disabled={busy || !nextStatus}
                      onClick={() =>
                        runAction(async () => {
                          const res = await requestApi.updateStatus(id, {
                            status: nextStatus,
                            remarks: statusRemarks || undefined,
                          });
                          setStatusRemarks('');
                          return res;
                        }, 'Status transitioned')
                      }
                    >
                      Apply Status Change
                    </Button>
                  </div>
                )}

                {/* Resolve Ticket */}
                {(detail.status === 'ASSIGNED' ||
                  detail.status === 'IN_PROGRESS' ||
                  detail.status === 'ON_HOLD') && (
                  <div className="space-y-2 border-t pt-4">
                    <Label>Resolve Request</Label>
                    <Textarea
                      rows={3}
                      value={resolutionNotes}
                      onChange={(e) => setResolutionNotes(e.target.value)}
                      placeholder="Summarize root cause and resolution steps..."
                    />
                    <Button
                      className="w-full bg-emerald-600 text-white hover:bg-emerald-700"
                      size="sm"
                      disabled={busy || resolutionNotes.trim().length < 5}
                      onClick={() =>
                        runAction(async () => {
                          const res = await requestApi.resolve(id, { resolutionNotes });
                          setResolutionNotes('');
                          return res;
                        }, 'Service request marked RESOLVED')
                      }
                    >
                      <CheckCircle2 className="h-4 w-4" />
                      Mark as Resolved
                    </Button>
                  </div>
                )}
              </CardContent>
            </Card>
          )}

          {/* Status Timeline */}
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <Clock className="h-4 w-4" />
                Status Timeline
              </CardTitle>
            </CardHeader>
            <CardContent>
              <ol className="relative ml-2 space-y-4 border-l border-border pl-4">
                {detail.statusHistory.map((h) => (
                  <li key={h.id} className="relative">
                    <span className="absolute -left-[21px] top-1.5 h-2.5 w-2.5 rounded-full border-2 border-card bg-primary" />
                    <div className="flex flex-wrap items-center gap-1.5 text-xs font-semibold">
                      {h.oldStatus ? (
                        <>
                          <span>{h.oldStatus}</span>
                          <span>→</span>
                          <span className="text-primary">{h.newStatus}</span>
                        </>
                      ) : (
                        <span className="text-primary">{h.newStatus}</span>
                      )}
                    </div>
                    {h.remarks && <p className="mt-0.5 text-xs text-foreground">{h.remarks}</p>}
                    <p className="mt-0.5 text-[11px] text-muted-foreground">
                      {h.changedByName} • {formatDateTime(h.changedAt)}
                    </p>
                  </li>
                ))}
              </ol>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
