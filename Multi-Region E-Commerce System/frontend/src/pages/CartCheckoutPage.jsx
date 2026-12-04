import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Trash2, Plus, Minus, ShieldCheck, ArrowRight } from 'lucide-react';
import { cartApi, orderApi } from '../services/api';
import { useStore } from '../context/StoreContext';
import { formatMoney } from '../utils/formatters';

export default function CartCheckoutPage() {
  const { user, activeRegionCode, cart, setCart, refreshCart, showToast } = useStore();
  const navigate = useNavigate();

  const [paymentMethod, setPaymentMethod] = useState('CARD');
  const [shippingName, setShippingName] = useState(user?.fullName || '');
  const [shippingAddress, setShippingAddress] = useState('');
  const [shippingCity, setShippingCity] = useState('');
  const [shippingPostalCode, setShippingPostalCode] = useState('');
  const [shippingPhone, setShippingPhone] = useState(user?.phone || '');
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (!user) {
    return (
      <div className="mx-auto max-w-xl px-4 py-16 text-center">
        <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
          <h2 className="text-xl font-bold text-slate-900">Sign in to view your regional cart</h2>
          <p className="mt-2 text-sm text-slate-500">
            Your shopping cart is synchronized per region and warehouse.
          </p>
          <Link
            to="/login"
            className="mt-5 inline-flex items-center gap-2 rounded-xl bg-blue-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-blue-700"
          >
            Go to Sign In <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </div>
    );
  }

  const updateQty = async (itemId, nextQty) => {
    try {
      const updated = nextQty < 1 ? await cartApi.removeItem(itemId) : await cartApi.updateItem(itemId, nextQty);
      setCart(updated);
    } catch (err) {
      showToast(err.response?.data?.message || 'Unable to update quantity', 'error');
    }
  };

  const removeItem = async (itemId) => {
    try {
      const updated = await cartApi.removeItem(itemId);
      setCart(updated);
      showToast('Item removed from cart', 'info');
    } catch (err) {
      showToast(err.response?.data?.message || 'Unable to remove item', 'error');
    }
  };

  const handleCheckout = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const order = await orderApi.checkout({
        regionCode: activeRegionCode,
        paymentMethod,
        shippingName,
        shippingAddress,
        shippingCity,
        shippingPostalCode,
        shippingPhone,
        notes,
      });
      await refreshCart(activeRegionCode);
      showToast(`Order ${order.orderNumber} placed!`);
      navigate('/orders');
    } catch (err) {
      showToast(err.response?.data?.message || 'Checkout failed', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const items = cart?.items || [];

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Regional Cart &amp; Checkout</h1>
          <p className="text-sm text-slate-500">
            Active region: <strong>{cart?.regionName || activeRegionCode}</strong> ({cart?.currencyCode || 'USD'})
          </p>
        </div>
        <Link to="/" className="text-sm font-semibold text-blue-600 hover:underline">
          Continue Shopping
        </Link>
      </div>

      {items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <p className="text-sm font-medium text-slate-600">
            Your cart for <strong>{activeRegionCode}</strong> is empty.
          </p>
          <Link
            to="/"
            className="mt-4 inline-flex rounded-xl bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700"
          >
            Browse Regional Catalog
          </Link>
        </div>
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          {/* Cart Items */}
          <div className="space-y-4 lg:col-span-7">
            {items.map((item) => (
              <div
                key={item.id}
                className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:flex-row sm:items-center"
              >
                <div>
                  <div className="font-mono text-xs text-slate-400">{item.productSku}</div>
                  <div className="font-bold text-slate-900">{item.productName}</div>
                  <div className="text-xs text-slate-500">
                    Unit: {formatMoney(item.unitPrice, cart.currencySymbol, cart.currencyCode)} · Stock: {item.availableStock}
                  </div>
                </div>

                <div className="flex items-center gap-4">
                  <div className="flex items-center rounded-xl border border-slate-200">
                    <button
                      type="button"
                      onClick={() => updateQty(item.id, item.quantity - 1)}
                      className="p-2 text-slate-600 hover:bg-slate-100"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <span className="px-3 text-sm font-semibold">{item.quantity}</span>
                    <button
                      type="button"
                      onClick={() => updateQty(item.id, item.quantity + 1)}
                      disabled={item.quantity >= item.availableStock}
                      className="p-2 text-slate-600 hover:bg-slate-100 disabled:opacity-40"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  <div className="w-24 text-right font-bold text-slate-900">
                    {formatMoney(item.lineTotal, cart.currencySymbol, cart.currencyCode)}
                  </div>

                  <button
                    type="button"
                    onClick={() => removeItem(item.id)}
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}

            {/* Cost Summary */}
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="text-sm font-bold uppercase tracking-wide text-slate-500">
                Regional Pricing Breakdown
              </h3>
              <div className="mt-3 space-y-2 text-sm">
                <div className="flex justify-between text-slate-600">
                  <span>Subtotal</span>
                  <span>{formatMoney(cart.subtotalAmount, cart.currencySymbol, cart.currencyCode)}</span>
                </div>
                <div className="flex justify-between text-slate-600">
                  <span>Regional Tax ({cart.taxRatePercent}%)</span>
                  <span>{formatMoney(cart.taxAmount, cart.currencySymbol, cart.currencyCode)}</span>
                </div>
                <div className="flex justify-between text-slate-600">
                  <span>Regional Shipping</span>
                  <span>{formatMoney(cart.shippingAmount, cart.currencySymbol, cart.currencyCode)}</span>
                </div>
                <div className="flex justify-between border-t border-slate-200 pt-2 text-base font-extrabold text-slate-900">
                  <span>Total ({cart.currencyCode})</span>
                  <span>{formatMoney(cart.totalAmount, cart.currencySymbol, cart.currencyCode)}</span>
                </div>
                <div className="text-right text-xs text-slate-400">
                  USD Equivalent: ${Number(cart.totalAmountUsd).toFixed(2)}
                </div>
              </div>
            </div>
          </div>

          {/* Checkout Form */}
          <form
            onSubmit={handleCheckout}
            className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-5"
          >
            <h2 className="text-lg font-bold text-slate-900">Shipping &amp; Payment</h2>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Recipient Name</label>
              <input
                required
                value={shippingName}
                onChange={(e) => setShippingName(e.target.value)}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Street Address</label>
              <input
                required
                value={shippingAddress}
                onChange={(e) => setShippingAddress(e.target.value)}
                placeholder="100 Cloud Way, Apt 4B"
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">City</label>
                <input
                  required
                  value={shippingCity}
                  onChange={(e) => setShippingCity(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Postal Code</label>
                <input
                  required
                  value={shippingPostalCode}
                  onChange={(e) => setShippingPostalCode(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Phone</label>
                <input
                  required
                  value={shippingPhone}
                  onChange={(e) => setShippingPhone(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Payment Method</label>
                <select
                  value={paymentMethod}
                  onChange={(e) => setPaymentMethod(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
                >
                  <option value="CARD">Credit / Debit Card</option>
                  <option value="UPI">UPI (India)</option>
                  <option value="SEPA">SEPA Instant (EU)</option>
                  <option value="WIRE">Corporate Wire</option>
                </select>
              </div>
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Delivery Notes (Optional)</label>
              <input
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Gate code or delivery window"
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500"
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 py-3 text-sm font-bold text-white shadow-sm hover:bg-blue-700 disabled:opacity-60"
            >
              <ShieldCheck className="h-4 w-4" />
              {submitting
                ? 'Processing Order...'
                : `Pay ${formatMoney(cart.totalAmount, cart.currencySymbol, cart.currencyCode)} & Place Order`}
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
