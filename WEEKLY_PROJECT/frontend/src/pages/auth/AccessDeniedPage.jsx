import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldOff } from 'lucide-react';
import { Button } from '@/components/ui/button';

export function AccessDeniedPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-background p-6 text-center">
      <div className="mb-4 rounded-full bg-rose-500/15 p-4 text-rose-600">
        <ShieldOff className="h-10 w-10" />
      </div>
      <h1 className="text-2xl font-bold">Access Denied (403)</h1>
      <p className="mt-2 max-w-md text-sm text-muted-foreground">
        You do not have the required role permissions to view this page. If you believe this is an error,
        please contact your system administrator.
      </p>
      <div className="mt-6">
        <Link to="/dashboard">
          <Button>Return to Dashboard</Button>
        </Link>
      </div>
    </div>
  );
}
