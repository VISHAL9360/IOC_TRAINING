import React, { useEffect, useState } from 'react';
import { PackageCheck, MapPin, XCircle } from 'lucide-react';
import { orderApi } from '../services/api';
import { useStore } from '../context/StoreContext';
import { formatDateTime, formatMoney, ORDER_STATUS_STYLES } from '../utils/formatters';

export default function OrdersPage() {
  const { showToast } = useStore();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);

  const loadOrders = () => {
    setLoading(true);
    orderApi
      .myOrders()
      .then(setOrders)
      .catch(() => showToast('Failed to load orders', 'error'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadOrders();
  }, []);

  const handleCancel = async (orderId) => {
    try {
      await orderApi.cancelMyOrder(orderId);
      showToast('Order cancelled and warehouse inventory restored');
      loadOrders();
    } catch (err) {
      showToast(err.response?.data?.message || 'Unable to cancel order', 'error');
    }
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6">
      <h1 className="mb-6 text-2xl font-bold text-slate-900">My Multi-Region Orders</h1>

      {loading ? (
        <div className="space-y-4">
          {[1, 2].map((n) => (
            <div key={n} className="h-40 animate-pulse rounded-2xl border border-slate-200 bg-white" />
          ))}
        </div>
      ) : orders.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center text-sm text-slate-500">
          You have not placed any orders yet.
        </div>
      ) : (
        <div className="space-y-5">
          {orders.map((order) => (
            <div key={order.id} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="flex flex-wrap items-start justify-between gap-4 border-b border-slate-100 pb-4">
                <div>
                  <div className="flex items-center gap-2.5">
                    <span className="font-mono text-base font-bold text-slate-900">{order.orderNumber}</span>
                    <span
                      className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                        ORDER_STATUS_STYLES[order.status] || 'bg-slate-100 text-slate-700'
                      }`}
                    >
                      {order.status}
                    </span>
                    <span className="rounded-md bg-blue-50 px-2 py-0.5 text-xs font-semibold text-blue-700">
                      {order.regionCode} · {order.fulfillmentWarehouse}
                    </span>
                  </div>
                  <div className="mt-1 text-xs text-slate-500">
                    Placed {formatDateTime(order.createdAt)} · Payment: {order.paymentMethod} ({order.paymentStatus})
                  </div>
                </div>

                <div className="text-right">
                  <div className="text-xl font-extrabold text-slate-900">
                    {formatMoney(order.totalAmount, order.currencySymbol, order.currencyCode)}
                  </div>
                  <div className="text-xs text-slate-400">USD Eq: ${Number(order.totalAmountUsd).toFixed(2)}</div>
                </div>
              </div>

              <div className="mt-4 grid gap-4 md:grid-cols-2">
                <div>
                  <div className="mb-2 text-xs font-bold uppercase text-slate-400">Items</div>
                  <ul className="space-y-1.5 text-sm">
                    {order.items.map((item) => (
                      <li key={item.id} className="flex justify-between text-slate-700">
                        <span>
                          {item.productName} <span className="text-xs text-slate-400">× {item.quantity}</span>
                        </span>
                        <span className="font-semibold">
                          {formatMoney(item.lineTotal, order.currencySymbol, order.currencyCode)}
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>

                <div className="rounded-xl bg-slate-50 p-3 text-xs text-slate-600">
                  <div className="mb-1 flex items-center gap-1 font-bold text-slate-700">
                    <MapPin className="h-3.5 w-3.5 text-blue-600" />
                    Shipping Destination
                  </div>
                  <div>{order.shippingName}</div>
                  <div>
                    {order.shippingAddress}, {order.shippingCity} {order.shippingPostalCode}
                  </div>
                  {order.trackingNumber && (
                    <div className="mt-2 inline-flex items-center gap-1 font-semibold text-purple-700">
                      <PackageCheck className="h-3.5 w-3.5" />
                      Tracking: {order.trackingNumber}
                    </div>
                  )}
                </div>
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3">
                <div className="flex flex-wrap gap-2 text-[11px] text-slate-500">
                  {order.statusHistory?.map((h) => (
                    <span key={h.id} className="rounded-md bg-slate-100 px-2 py-0.5">
                      {h.newStatus} ({formatDateTime(h.changedAt)})
                    </span>
                  ))}
                </div>

                {(order.status === 'PENDING' || order.status === 'CONFIRMED') && (
                  <button
                    type="button"
                    onClick={() => handleCancel(order.id)}
                    className="inline-flex items-center gap-1 rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100"
                  >
                    <XCircle className="h-3.5 w-3.5" />
                    Cancel Order
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
