import React from 'react';
import { Link, NavLink } from 'react-router-dom';
import { Globe2, ShoppingCart, Package, LayoutDashboard, LogOut, UserCircle } from 'lucide-react';
import { useStore } from '../context/StoreContext';

export default function Navbar() {
  const { user, isStaff, regions, activeRegionCode, selectRegion, cart, logout, toast } = useStore();

  const linkClass = ({ isActive }) =>
    `inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-medium transition ${
      isActive ? 'bg-blue-600 text-white shadow-sm' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <>
      <header className="sticky top-0 z-40 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6">
          <div className="flex items-center gap-6">
            <Link to="/" className="flex items-center gap-2.5 text-slate-900">
              <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-600 text-white shadow-sm">
                <Globe2 className="h-5 w-5" />
              </span>
              <div>
                <div className="text-base font-bold leading-tight tracking-tight">GlobeCart</div>
                <div className="text-[11px] font-medium text-slate-500">Multi-Region Commerce</div>
              </div>
            </Link>

            <nav className="hidden items-center gap-1 md:flex">
              <NavLink to="/" end className={linkClass}>
                Storefront
              </NavLink>
              {user && (
                <NavLink to="/orders" className={linkClass}>
                  <Package className="h-4 w-4" />
                  My Orders
                </NavLink>
              )}
              {isStaff && (
                <NavLink to="/admin" className={linkClass}>
                  <LayoutDashboard className="h-4 w-4" />
                  Regional Ops
                </NavLink>
              )}
            </nav>
          </div>

          <div className="flex items-center gap-3">
            {/* Live Region & Currency Switcher */}
            <label className="flex items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs font-medium text-slate-700">
              <Globe2 className="h-3.5 w-3.5 text-blue-600" />
              <select
                aria-label="Active Region"
                value={activeRegionCode}
                onChange={(e) => selectRegion(e.target.value)}
                className="bg-transparent font-semibold text-slate-800 outline-none"
              >
                {regions.length === 0 ? (
                  <option value="US-EAST">US-EAST ($ USD)</option>
                ) : (
                  regions.map((r) => (
                    <option key={r.regionCode} value={r.regionCode}>
                      {r.regionCode} ({r.currencySymbol} {r.currencyCode})
                    </option>
                  ))
                )}
              </select>
            </label>

            <Link
              to="/cart"
              className="relative inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <ShoppingCart className="h-4 w-4 text-blue-600" />
              <span className="hidden sm:inline">Cart</span>
              <span className="rounded-full bg-blue-600 px-1.5 py-0.5 text-xs font-bold text-white">
                {cart?.totalItemCount ?? 0}
              </span>
            </Link>

            {user ? (
              <div className="flex items-center gap-2 border-l border-slate-200 pl-3">
                <div className="hidden text-right sm:block">
                  <div className="text-xs font-semibold text-slate-800">{user.fullName}</div>
                  <div className="text-[11px] font-medium text-blue-600">{user.role}</div>
                </div>
                <button
                  type="button"
                  onClick={logout}
                  title="Sign Out"
                  className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-600 hover:bg-rose-50 hover:text-rose-700"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  <span className="hidden sm:inline">Logout</span>
                </button>
              </div>
            ) : (
              <Link
                to="/login"
                className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800"
              >
                <UserCircle className="h-4 w-4" />
                Sign In
              </Link>
            )}
          </div>
        </div>
      </header>

      {toast && (
        <div className="fixed bottom-5 right-5 z-50">
          <div
            className={`rounded-xl px-4 py-3 text-sm font-medium shadow-lg ${
              toast.type === 'error'
                ? 'bg-rose-600 text-white'
                : toast.type === 'info'
                ? 'bg-slate-800 text-white'
                : 'bg-emerald-600 text-white'
            }`}
          >
            {toast.message}
          </div>
        </div>
      )}
    </>
  );
}
