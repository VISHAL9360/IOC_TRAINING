import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Globe2, KeyRound } from 'lucide-react';
import { authApi } from '../services/api';
import { useStore } from '../context/StoreContext';

const DEMO_USERS = [
  { label: 'Global Admin', email: 'admin@globecart.local', password: 'Password@123' },
  { label: 'EU Regional Mgr', email: 'manager.eu@globecart.local', password: 'Password@123' },
  { label: 'India Customer', email: 'customer@globecart.local', password: 'Password@123' },
];

export default function LoginPage() {
  const { loginSuccess, regions, showToast } = useStore();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [phone, setPhone] = useState('');
  const [preferredRegionCode, setPreferredRegionCode] = useState('US-EAST');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data =
        mode === 'login'
          ? await authApi.login({ email, password })
          : await authApi.register({ fullName, email, password, phone, preferredRegionCode });
      loginSuccess(data);
      showToast(`Welcome, ${data.user.fullName}`);
      navigate(data.user.role === 'CUSTOMER' ? '/' : '/admin');
    } catch (err) {
      setError(err.response?.data?.message || 'Authentication failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-[calc(100vh-70px)] items-center justify-center px-4 py-10">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex items-center gap-2.5 text-slate-900">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-600 text-white">
            <Globe2 className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-xl font-bold">{mode === 'login' ? 'Sign In to GlobeCart' : 'Create Account'}</h1>
            <p className="text-xs text-slate-500">Multi-Region E-Commerce Platform</p>
          </div>
        </div>

        <div className="mt-5 grid grid-cols-2 rounded-xl bg-slate-100 p-1 text-xs font-semibold">
          <button
            type="button"
            onClick={() => setMode('login')}
            className={`rounded-lg py-2 ${mode === 'login' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-500'}`}
          >
            Sign In
          </button>
          <button
            type="button"
            onClick={() => setMode('register')}
            className={`rounded-lg py-2 ${mode === 'register' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-500'}`}
          >
            Register
          </button>
        </div>

        {error && (
          <div className="mt-4 rounded-xl border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-medium text-rose-700">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          {mode === 'register' && (
            <>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Full Name</label>
                <input
                  required
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-600">Phone</label>
                  <input
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-600">Home Region</label>
                  <select
                    value={preferredRegionCode}
                    onChange={(e) => setPreferredRegionCode(e.target.value)}
                    className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
                  >
                    {(regions.length ? regions : [{ regionCode: 'US-EAST' }, { regionCode: 'EU-WEST' }, { regionCode: 'AP-SOUTH' }, { regionCode: 'AP-EAST' }]).map(
                      (r) => (
                        <option key={r.regionCode} value={r.regionCode}>
                          {r.regionCode}
                        </option>
                      )
                    )}
                  </select>
                </div>
              </div>
            </>
          )}

          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@company.com"
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Password</label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 py-2.5 text-sm font-bold text-white hover:bg-blue-700 disabled:opacity-60"
          >
            <KeyRound className="h-4 w-4" />
            {loading ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Account'}
          </button>
        </form>

        {mode === 'login' && (
          <div className="mt-6 border-t border-slate-100 pt-4">
            <div className="mb-2 text-[11px] font-semibold uppercase tracking-wide text-slate-400">
              Quick Demo Credentials
            </div>
            <div className="flex flex-wrap gap-2">
              {DEMO_USERS.map((d) => (
                <button
                  key={d.email}
                  type="button"
                  onClick={() => {
                    setEmail(d.email);
                    setPassword(d.password);
                  }}
                  className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-blue-50 hover:text-blue-700"
                >
                  {d.label}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
