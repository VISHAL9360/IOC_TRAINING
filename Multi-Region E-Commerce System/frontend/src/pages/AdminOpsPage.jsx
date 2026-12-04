import React, { useEffect, useState } from 'react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
} from 'recharts';
import {
  BarChart3,
  Boxes,
  ClipboardList,
  Globe,
  AlertTriangle,
  Plus,
  Save,
} from 'lucide-react';
import { analyticsApi, catalogApi, inventoryApi, orderApi, regionApi } from '../services/api';
import { useStore } from '../context/StoreContext';
import { formatMoney, ORDER_STATUS_STYLES } from '../utils/formatters';

const PIE_COLORS = ['#f59e0b', '#3b82f6', '#6366f1', '#8b5cf6', '#10b981', '#ef4444'];

const NEXT_STATUS_OPTIONS = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PACKED', 'SHIPPED', 'CANCELLED'],
  PACKED: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: [],
};

export default function AdminOpsPage() {
  const { user, regions, refreshRegions, showToast } = useStore();
  const [tab, setTab] = useState('analytics');
  const [dashboard, setDashboard] = useState(null);
  const [inventory, setInventory] = useState([]);
  const [invRegionFilter, setInvRegionFilter] = useState('');
  const [lowStockOnly, setLowStockOnly] = useState(false);
  const [orders, setOrders] = useState([]);
  const [orderRegionFilter, setOrderRegionFilter] = useState('');
  const [categories, setCategories] = useState([]);
  const [invEdits, setInvEdits] = useState({});
  const [trackingInputs, setTrackingInputs] = useState({});

  const [newProduct, setNewProduct] = useState({
    sku: '',
    name: '',
    brand: '',
    description: '',
    basePriceUsd: '',
    categoryId: '',
  });

  const loadAnalytics = async () => {
    try {
      setDashboard(await analyticsApi.dashboard());
    } catch {
      showToast('Failed to load analytics', 'error');
    }
  };

  const loadInventory = async () => {
    try {
      const list = await inventoryApi.list({
        regionCode: invRegionFilter || undefined,
        lowStockOnly,
      });
      setInventory(list);
      const map = {};
      list.forEach((item) => {
        map[item.id] = {
          stockQuantity: item.stockQuantity,
          reorderThreshold: item.reorderThreshold,
          localPriceOverride: item.localPriceOverride ?? '',
        };
      });
      setInvEdits(map);
    } catch {
      showToast('Failed to load inventory', 'error');
    }
  };

  const loadOrders = async () => {
    try {
      setOrders(
        await orderApi.allOrders({
          regionCode: orderRegionFilter || undefined,
        })
      );
    } catch {
      showToast('Failed to load orders', 'error');
    }
  };

  useEffect(() => {
    loadAnalytics();
    catalogApi.listCategories().then((cats) => {
      setCategories(cats);
      if (cats.length > 0) {
        setNewProduct((prev) => ({ ...prev, categoryId: String(cats[0].id) }));
      }
    });
  }, []);

  useEffect(() => {
    if (tab === 'inventory') loadInventory();
    if (tab === 'orders') loadOrders();
    if (tab === 'analytics') loadAnalytics();
  }, [tab, invRegionFilter, lowStockOnly, orderRegionFilter]);

  const handleSaveInventory = async (id) => {
    const draft = invEdits[id];
    try {
      await inventoryApi.update(id, {
        stockQuantity: Number(draft.stockQuantity),
        reorderThreshold: Number(draft.reorderThreshold),
        localPriceOverride:
          draft.localPriceOverride === '' || draft.localPriceOverride === null
            ? null
            : Number(draft.localPriceOverride),
      });
      showToast('Regional inventory updated');
      loadInventory();
      loadAnalytics();
    } catch (err) {
      showToast(err.response?.data?.message || 'Update failed', 'error');
    }
  };

  const handleAdvanceOrder = async (orderId, newStatus) => {
    try {
      await orderApi.updateStatus(orderId, {
        newStatus,
        trackingNumber: trackingInputs[orderId] || undefined,
      });
      showToast(`Order updated to ${newStatus}`);
      loadOrders();
      loadAnalytics();
    } catch (err) {
      showToast(err.response?.data?.message || 'Status transition failed', 'error');
    }
  };

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    try {
      await catalogApi.createProduct({
        ...newProduct,
        basePriceUsd: Number(newProduct.basePriceUsd),
        categoryId: Number(newProduct.categoryId),
      });
      showToast('Product created and provisioned across all regions');
      setNewProduct({
        sku: '',
        name: '',
        brand: '',
        description: '',
        basePriceUsd: '',
        categoryId: categories[0]?.id ? String(categories[0].id) : '',
      });
      loadAnalytics();
    } catch (err) {
      showToast(err.response?.data?.message || 'Failed to create product', 'error');
    }
  };

  const handleRegionTaxUpdate = async (region) => {
    const input = window.prompt(
      `Update tax rate (%) for ${region.regionCode} (${region.currencyCode}):`,
      String(region.taxRatePercent)
    );
    if (input === null) return;
    const tax = Number(input);
    if (Number.isNaN(tax) || tax < 0 || tax > 50) {
      showToast('Invalid tax percentage (0-50)', 'error');
      return;
    }
    try {
      await regionApi.update(region.id, {
        regionCode: region.regionCode,
        name: region.name,
        currencyCode: region.currencyCode,
        currencySymbol: region.currencySymbol,
        exchangeRateFromUsd: region.exchangeRateFromUsd,
        taxRatePercent: tax,
        shippingBaseFee: region.shippingBaseFee,
        estimatedDeliveryDays: region.estimatedDeliveryDays,
        warehouseCode: region.warehouseCode,
        warehouseCity: region.warehouseCity,
        active: region.active,
      });
      await refreshRegions();
      showToast(`Updated tax rate for ${region.regionCode}`);
    } catch (err) {
      showToast(err.response?.data?.message || 'Failed to update region', 'error');
    }
  };

  if (!user || (user.role !== 'ADMIN' && user.role !== 'REGIONAL_MANAGER')) {
    return (
      <div className="mx-auto max-w-xl px-4 py-16 text-center">
        <div className="rounded-2xl border border-slate-200 bg-white p-8">
          <h2 className="text-lg font-bold text-slate-900">Staff Access Required</h2>
          <p className="mt-1 text-sm text-slate-500">
            Sign in as Admin or Regional Manager to access operations.
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Global &amp; Regional Operations Console</h1>
          <p className="text-sm text-slate-500">
            Manage regional warehouses, multi-currency pricing overrides, fulfillment queues, and analytics.
          </p>
        </div>

        <div className="flex flex-wrap gap-2 rounded-xl border border-slate-200 bg-white p-1">
          {[
            { id: 'analytics', label: 'Analytics', icon: BarChart3 },
            { id: 'inventory', label: 'Warehouses', icon: Boxes },
            { id: 'orders', label: 'Fulfillment', icon: ClipboardList },
            { id: 'catalog', label: 'Catalog & Regions', icon: Globe },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setTab(item.id)}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                  tab === item.id ? 'bg-blue-600 text-white' : 'text-slate-600 hover:bg-slate-100'
                }`}
              >
                <Icon className="h-3.5 w-3.5" />
                {item.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* TAB 1: ANALYTICS */}
      {tab === 'analytics' && dashboard && (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-semibold uppercase text-slate-400">Global Revenue (USD Eq.)</div>
              <div className="mt-1 text-2xl font-extrabold text-slate-900">
                ${Number(dashboard.totalRevenueUsd).toLocaleString(undefined, { minimumFractionDigits: 2 })}
              </div>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-semibold uppercase text-slate-400">Total Orders</div>
              <div className="mt-1 text-2xl font-extrabold text-blue-600">{dashboard.totalOrders}</div>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-semibold uppercase text-slate-400">Active Regions / SKUs</div>
              <div className="mt-1 text-2xl font-extrabold text-slate-900">
                {dashboard.activeRegions} / {dashboard.totalProducts}
              </div>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-semibold uppercase text-slate-400">Low-Stock Alerts</div>
              <div className="mt-1 text-2xl font-extrabold text-amber-600">{dashboard.lowStockCount}</div>
            </div>
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="mb-4 text-sm font-bold text-slate-800">Revenue by Region (USD Equivalent)</h3>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={dashboard.salesByRegion}>
                    <XAxis dataKey="regionCode" tick={{ fontSize: 12 }} />
                    <YAxis tick={{ fontSize: 12 }} />
                    <Tooltip formatter={(v) => [`$${Number(v).toFixed(2)}`, 'USD Revenue']} />
                    <Bar dataKey="usdRevenue" fill="#2563eb" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="mb-4 text-sm font-bold text-slate-800">Orders by Fulfillment Status</h3>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={dashboard.ordersByStatus.filter((s) => s.count > 0)}
                      dataKey="count"
                      nameKey="status"
                      cx="50%"
                      cy="50%"
                      outerRadius={85}
                      label={(e) => `${e.status} (${e.count})`}
                    >
                      {dashboard.ordersByStatus.map((entry, idx) => (
                        <Cell key={entry.status} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="mb-3 text-sm font-bold text-slate-800">Regional Currency Breakdown</h3>
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 text-slate-400">
                    <th className="py-2">Region</th>
                    <th className="py-2">Orders</th>
                    <th className="py-2">Local Revenue</th>
                    <th className="py-2">USD Eq.</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {dashboard.salesByRegion.map((r) => (
                    <tr key={r.regionCode}>
                      <td className="py-2 font-semibold text-slate-800">{r.regionCode}</td>
                      <td className="py-2">{r.orderCount}</td>
                      <td className="py-2 font-semibold">
                        {formatMoney(r.localRevenue, r.currencySymbol, r.currencyCode)}
                      </td>
                      <td className="py-2 text-slate-500">${Number(r.usdRevenue).toFixed(2)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="mb-3 flex items-center gap-1.5 text-sm font-bold text-slate-800">
                <AlertTriangle className="h-4 w-4 text-amber-500" />
                Low-Stock Warehouse Alerts
              </h3>
              {dashboard.lowStockAlerts.length === 0 ? (
                <p className="text-xs text-slate-500">All regional warehouses are healthy.</p>
              ) : (
                <div className="max-h-56 space-y-2 overflow-y-auto">
                  {dashboard.lowStockAlerts.map((item) => (
                    <div
                      key={item.id}
                      className="flex items-center justify-between rounded-xl border border-amber-100 bg-amber-50/70 px-3 py-2 text-xs"
                    >
                      <div>
                        <span className="font-bold text-slate-800">{item.productName}</span>
                        <div className="text-slate-500">
                          {item.regionCode} ({item.warehouseCode}) · Threshold {item.reorderThreshold}
                        </div>
                      </div>
                      <span className="rounded-full bg-amber-200 px-2.5 py-0.5 font-bold text-amber-900">
                        {item.availableQuantity} left
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* TAB 2: REGIONAL INVENTORY */}
      {tab === 'inventory' && (
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <select
                value={invRegionFilter}
                onChange={(e) => setInvRegionFilter(e.target.value)}
                className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold"
              >
                <option value="">All Regions</option>
                {regions.map((r) => (
                  <option key={r.regionCode} value={r.regionCode}>
                    {r.regionCode} ({r.warehouseCode})
                  </option>
                ))}
              </select>
              <label className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600">
                <input
                  type="checkbox"
                  checked={lowStockOnly}
                  onChange={(e) => setLowStockOnly(e.target.checked)}
                />
                Low stock only
              </label>
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-400">
                  <th className="py-2">SKU / Product</th>
                  <th className="py-2">Region &amp; Hub</th>
                  <th className="py-2">Stock Qty</th>
                  <th className="py-2">Threshold</th>
                  <th className="py-2">Local Price Override</th>
                  <th className="py-2">Effective Price</th>
                  <th className="py-2">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {inventory.map((row) => {
                  const edit = invEdits[row.id] || {};
                  return (
                    <tr key={row.id}>
                      <td className="py-2.5">
                        <div className="font-semibold text-slate-800">{row.productName}</div>
                        <div className="font-mono text-[11px] text-slate-400">{row.productSku}</div>
                      </td>
                      <td className="py-2.5">
                        <span className="font-semibold">{row.regionCode}</span>
                        <div className="text-[11px] text-slate-400">{row.warehouseCode}</div>
                      </td>
                      <td className="py-2.5">
                        <input
                          type="number"
                          min="0"
                          value={edit.stockQuantity ?? 0}
                          onChange={(e) =>
                            setInvEdits((prev) => ({
                              ...prev,
                              [row.id]: { ...prev[row.id], stockQuantity: e.target.value },
                            }))
                          }
                          className="w-20 rounded-lg border border-slate-200 px-2 py-1"
                        />
                      </td>
                      <td className="py-2.5">
                        <input
                          type="number"
                          min="0"
                          value={edit.reorderThreshold ?? 0}
                          onChange={(e) =>
                            setInvEdits((prev) => ({
                              ...prev,
                              [row.id]: { ...prev[row.id], reorderThreshold: e.target.value },
                            }))
                          }
                          className="w-16 rounded-lg border border-slate-200 px-2 py-1"
                        />
                      </td>
                      <td className="py-2.5">
                        <input
                          type="number"
                          step="0.01"
                          placeholder="FX auto"
                          value={edit.localPriceOverride ?? ''}
                          onChange={(e) =>
                            setInvEdits((prev) => ({
                              ...prev,
                              [row.id]: { ...prev[row.id], localPriceOverride: e.target.value },
                            }))
                          }
                          className="w-28 rounded-lg border border-slate-200 px-2 py-1"
                        />
                      </td>
                      <td className="py-2.5 font-semibold text-slate-800">
                        {formatMoney(row.effectiveRegionalPrice, row.currencySymbol, row.currencyCode)}
                      </td>
                      <td className="py-2.5">
                        <button
                          type="button"
                          onClick={() => handleSaveInventory(row.id)}
                          className="inline-flex items-center gap-1 rounded-lg bg-slate-900 px-2.5 py-1 text-white hover:bg-blue-600"
                        >
                          <Save className="h-3 w-3" /> Save
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* TAB 3: ORDERS FULFILLMENT */}
      {tab === 'orders' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-4">
            <select
              value={orderRegionFilter}
              onChange={(e) => setOrderRegionFilter(e.target.value)}
              className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold"
            >
              <option value="">All Regions</option>
              {regions.map((r) => (
                <option key={r.regionCode} value={r.regionCode}>
                  {r.regionCode}
                </option>
              ))}
            </select>
            <span className="text-xs text-slate-500">{orders.length} order(s)</span>
          </div>

          {orders.map((order) => {
            const nextOptions = NEXT_STATUS_OPTIONS[order.status] || [];
            return (
              <div key={order.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-sm font-bold">{order.orderNumber}</span>
                      <span
                        className={`rounded-full border px-2 py-0.5 text-[11px] font-semibold ${
                          ORDER_STATUS_STYLES[order.status]
                        }`}
                      >
                        {order.status}
                      </span>
                      <span className="rounded bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-700">
                        {order.regionCode} · {order.fulfillmentWarehouse}
                      </span>
                    </div>
                    <div className="mt-1 text-xs text-slate-500">
                      {order.customerName} ({order.customerEmail}) ·{' '}
                      {formatMoney(order.totalAmount, order.currencySymbol, order.currencyCode)}
                    </div>
                  </div>

                  {nextOptions.length > 0 && (
                    <div className="flex flex-wrap items-center gap-2">
                      <input
                        type="text"
                        placeholder="Tracking # (optional)"
                        value={trackingInputs[order.id] ?? order.trackingNumber ?? ''}
                        onChange={(e) =>
                          setTrackingInputs((prev) => ({ ...prev, [order.id]: e.target.value }))
                        }
                        className="rounded-lg border border-slate-200 px-2.5 py-1 text-xs"
                      />
                      {nextOptions.map((st) => (
                        <button
                          key={st}
                          type="button"
                          onClick={() => handleAdvanceOrder(order.id, st)}
                          className={`rounded-lg px-2.5 py-1 text-xs font-semibold ${
                            st === 'CANCELLED'
                              ? 'border border-rose-200 bg-rose-50 text-rose-700 hover:bg-rose-100'
                              : 'bg-blue-600 text-white hover:bg-blue-700'
                          }`}
                        >
                          Mark {st}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* TAB 4: CATALOG & REGIONS */}
      {tab === 'catalog' && (
        <div className="grid gap-6 lg:grid-cols-12">
          <form
            onSubmit={handleCreateProduct}
            className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm lg:col-span-5"
          >
            <h3 className="flex items-center gap-1.5 text-base font-bold text-slate-900">
              <Plus className="h-4 w-4 text-blue-600" />
              Add Global Product
            </h3>
            <div className="grid grid-cols-2 gap-3">
              <input
                required
                placeholder="SKU (e.g. GC-MON-901)"
                value={newProduct.sku}
                onChange={(e) => setNewProduct({ ...newProduct, sku: e.target.value })}
                className="rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
              <input
                required
                placeholder="Brand"
                value={newProduct.brand}
                onChange={(e) => setNewProduct({ ...newProduct, brand: e.target.value })}
                className="rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
            </div>
            <input
              required
              placeholder="Product Name"
              value={newProduct.name}
              onChange={(e) => setNewProduct({ ...newProduct, name: e.target.value })}
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
            />
            <div className="grid grid-cols-2 gap-3">
              <input
                required
                type="number"
                step="0.01"
                placeholder="Base Price (USD)"
                value={newProduct.basePriceUsd}
                onChange={(e) => setNewProduct({ ...newProduct, basePriceUsd: e.target.value })}
                className="rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
              <select
                value={newProduct.categoryId}
                onChange={(e) => setNewProduct({ ...newProduct, categoryId: e.target.value })}
                className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs"
              >
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>
            <textarea
              required
              rows={3}
              placeholder="Product description..."
              value={newProduct.description}
              onChange={(e) => setNewProduct({ ...newProduct, description: e.target.value })}
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
            />
            <button
              type="submit"
              className="w-full rounded-xl bg-blue-600 py-2.5 text-xs font-bold text-white hover:bg-blue-700"
            >
              Create &amp; Provision to All Regions
            </button>
          </form>

          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm lg:col-span-7">
            <h3 className="mb-3 text-base font-bold text-slate-900">Configured Regions &amp; Tax Rates</h3>
            <div className="space-y-3">
              {regions.map((r) => (
                <div
                  key={r.id}
                  className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-100 bg-slate-50 p-3.5 text-xs"
                >
                  <div>
                    <div className="font-bold text-slate-900">
                      {r.regionCode} — {r.name}
                    </div>
                    <div className="text-slate-500">
                      Hub: {r.warehouseCode} ({r.warehouseCity}) · Currency: {r.currencyCode} ({r.currencySymbol}) · FX: {r.exchangeRateFromUsd}
                    </div>
                    <div className="text-slate-600">
                      Tax: <strong>{r.taxRatePercent}%</strong> · Shipping:{' '}
                      {formatMoney(r.shippingBaseFee, r.currencySymbol, r.currencyCode)} · ETA: {r.estimatedDeliveryDays}d
                    </div>
                  </div>
                  {user.role === 'ADMIN' && (
                    <button
                      type="button"
                      onClick={() => handleRegionTaxUpdate(r)}
                      className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 font-semibold text-slate-700 hover:bg-slate-100"
                    >
                      Edit Tax %
                    </button>
                  )}
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
