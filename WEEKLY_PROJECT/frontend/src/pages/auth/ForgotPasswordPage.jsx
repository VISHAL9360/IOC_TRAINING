import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Loader2 } from 'lucide-react';
import api from '@/services/api';
import { AuthLayout } from '@/layouts/AuthLayout';
import { Button } from '@/components/ui/button';
import { Input, Label } from '@/components/ui/input';
import { Alert } from '@/components/ui/feedback';
import { getErrorMessage } from '@/utils/cn';

const schema = z.object({
  email: z.string().email('Enter a valid email address'),
});

export function ForgotPasswordPage() {
  const [serverError, setServerError] = useState('');
  const [result, setResult] = useState(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(schema) });

  const onSubmit = async (values) => {
    setServerError('');
    try {
      const res = await api.post('/auth/forgot-password', values);
      setResult(res.data);
    } catch (err) {
      setServerError(getErrorMessage(err));
    }
  };

  return (
    <AuthLayout title="Forgot password" subtitle="Request a password reset token for your account">
      {serverError && <Alert variant="error" className="mb-4">{serverError}</Alert>}
      {result && (
        <Alert variant="success" className="mb-4 space-y-2">
          <p>{result.message}</p>
          {result.devResetToken && (
            <div className="rounded bg-black/10 p-2 font-mono text-xs break-all dark:bg-white/10">
              Dev Reset Token: {result.devResetToken}
              <div className="mt-1">
                <Link
                  to={`/reset-password?token=${encodeURIComponent(result.devResetToken)}`}
                  className="font-sans font-semibold underline"
                >
                  Continue to Reset Password →
                </Link>
              </div>
            </div>
          )}
        </Alert>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div className="space-y-1.5">
          <Label htmlFor="email">Account Email</Label>
          <Input id="email" type="email" placeholder="name@company.com" {...register('email')} />
          {errors.email && <p className="text-xs text-rose-600">{errors.email.message}</p>}
        </div>

        <Button type="submit" className="w-full" disabled={isSubmitting}>
          {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
          Send Reset Instructions
        </Button>
      </form>

      <div className="mt-5 flex justify-between text-sm text-muted-foreground">
        <Link to="/login" className="text-primary hover:underline">Back to sign in</Link>
        <Link to="/reset-password" className="text-primary hover:underline">Have a token?</Link>
      </div>
    </AuthLayout>
  );
}
