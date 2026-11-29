import React from 'react';
import { Headset } from 'lucide-react';

export function AuthLayout({ title, subtitle, children }) {
  return (
    <div className="flex min-h-screen flex-col justify-center bg-gradient-to-br from-[#0f1d38] via-[#15284c] to-[#1d3666] px-4 py-10">
      <div className="mx-auto w-full max-w-md">
        <div className="mb-6 text-center text-white">
          <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-sky-500 shadow-lg">
            <Headset className="h-6 w-6 text-white" />
          </div>
          <h1 className="text-2xl font-bold tracking-tight">SRMS Enterprise</h1>
          <p className="mt-1 text-sm text-slate-300">Service Request Management Platform</p>
        </div>

        <div className="rounded-xl border border-white/10 bg-card p-6 text-card-foreground shadow-2xl sm:p-8">
          <div className="mb-5">
            <h2 className="text-xl font-semibold tracking-tight">{title}</h2>
            {subtitle && <p className="mt-1 text-sm text-muted-foreground">{subtitle}</p>}
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}
