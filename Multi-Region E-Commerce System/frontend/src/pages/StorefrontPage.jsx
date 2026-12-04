import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Search,
  MapPin,
  Truck,
  ShoppingBag,
  Layers,
  AlertTriangle,
  CheckCircle2,
  X,
} from 'lucide-react';
import { cartApi, catalogApi } from '../services/api';
import { useStore } from '../context/StoreContext';
import { formatMoney } from '../utils/formatters';

export default function StorefrontPage() {
  const { user, activeRegion, activeRegionCode, setCart, showToast } = useStore();
  const navigate = useNavigate();

  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [selectedCategoryId, setSelectedCategoryId] = useState('');
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [selectedProduct, setSelectedProduct] = useState(null);
  const [addingId, setAddingId] = useState(null);

  useEffect(() => {
    catalogApi.listCategories().then(setCategories).catch(() => {});
  }, []);

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    catalogApi
      .listProducts({
        regionCode: activeRegionCode,
        categoryId: selectedCategoryId || undefined,
        search: search || undefined,
      })
      .then((data) => {
        if (!ignore) setProducts(data);
      })
      .catch(() => {
        if (!ignore) showToast('Failed to load regional catalog', 'error');
      })
      .finally(() => {
        if (!ignore) setLoading(false);
      });
    return () => {
      ignore = true;
    };
  }, [activeRegionCode, selectedCategoryId, search, showToast]);

  const handleAddToCart = async (product) => {
    if (!user) {
      showToast('Please sign in to add items to your cart', 'info');
      navigate('/login');
      return;
    }
    setAddingId(product.id);
    try {
      const updatedCart = await cartApi.addItem({
        productId: product.id,
        regionCode: activeRegionCode,
        quantity: 1,
      });
      setCart(updatedCart);
      showToast(`Added ${product.name} (${activeRegionCode}) to cart`);
    } catch (err) {
      showToast(err.response?.data?.message || 'Could not add item to cart', 'error');
    } finally {
      setAddingId(null);
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
      {/* Regional Context Banner */}
      <div className="mb-6 rounded-2xl bg-gradient-to-r from-slate-900 via-blue-950 to-slate-900 p-6 text-white shadow-md">
        <div className="flex flex-col justify-between gap-4 md:flex-row md:items-center">
          <div>
            <div className="inline-flex items-center gap-2 rounded-full bg-blue-500/20 px-3 py-1 text-xs font-semibold text-blue-200">
              <MapPin className="h-3.5 w-3.5" />
              Active Storefront Region: {activeRegion.name || activeRegionCode}
            </div>
            <h1 className="mt-2 text-2xl font-bold tracking-tight sm:text-3xl">
              Global Tech &amp; Workspace Catalog
            </h1>
            <p className="mt-1 text-sm text-slate-300">
              Real-time regional pricing in <strong>{activeRegion.currencyCode}</strong>, local tax calculation ({activeRegion.taxRatePercent}%), and warehouse fulfillment.
            </p>
          </div>
          <div className="grid grid-cols-2 gap-3 text-xs sm:flex sm:gap-4">
            <div className="rounded-xl border border-white/10 bg-white/5 px-4 py-2.5">
              <div className="text-slate-400">Fulfillment Hub</div>
              <div className="mt-0.5 font-semibold text-white">{activeRegion.warehouseCode || 'WH-US-IAD'}</div>
              <div className="text-[11px] text-slate-300">{activeRegion.warehouseCity || 'Ashburn, VA'}</div>
            </div>
            <div className="rounded-xl border border-white/10 bg-white/5 px-4 py-2.5">
              <div className="text-slate-400">Estimated Delivery</div>
              <div className="mt-0.5 flex items-center gap-1 font-semibold text-emerald-300">
                <Truck className="h-3.5 w-3.5" />
                {activeRegion.estimatedDeliveryDays || 2} Business Days
              </div>
              <div className="text-[11px] text-slate-300">
                Base Ship: {formatMoney(activeRegion.shippingBaseFee, activeRegion.currencySymbol, activeRegion.currencyCode)}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Filters Bar */}
      <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative flex-1 max-w-md">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            type="text"
            placeholder="Search products, brands, or SKUs..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full rounded-xl border border-slate-200 bg-white py-2 pl-9 pr-3 text-sm outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => setSelectedCategoryId('')}
            className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
              selectedCategoryId === ''
                ? 'bg-slate-900 text-white'
                : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
            }`}
          >
            All Categories
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              type="button"
              onClick={() => setSelectedCategoryId(String(cat.id))}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                selectedCategoryId === String(cat.id)
                  ? 'bg-slate-900 text-white'
                  : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
              }`}
            >
              {cat.name}
            </button>
          ))}
        </div>
      </div>

      {/* Product Grid */}
      {loading ? (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((n) => (
            <div key={n} className="h-72 animate-pulse rounded-2xl border border-slate-200 bg-white p-5" />
          ))}
        </div>
      ) : products.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <p className="text-sm font-medium text-slate-600">No products match your search criteria.</p>
        </div>
      ) : (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {products.map((product) => {
            const outOfStock = product.regionalAvailableStock <= 0;
            return (
              <div
                key={product.id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-600">
                      {product.categoryName}
                    </span>
                    <span className="font-mono text-[11px] text-slate-400">{product.sku}</span>
                  </div>

                  <h3 className="mt-3 text-base font-bold text-slate-900">{product.name}</h3>
                  <div className="text-xs font-medium text-blue-600">{product.brand}</div>
                  <p className="mt-2 line-clamp-3 text-xs leading-relaxed text-slate-600">
                    {product.description}
                  </p>
                </div>

                <div className="mt-5 border-t border-slate-100 pt-4">
                  <div className="flex items-baseline justify-between">
                    <div>
                      <div className="text-xl font-extrabold text-slate-900">
                        {formatMoney(product.displayPrice, product.currencySymbol, product.currencyCode)}
                      </div>
                      <div className="text-[11px] text-slate-400">
                        Base USD: ${Number(product.basePriceUsd).toFixed(2)}
                        {product.priceOverridden && (
                          <span className="ml-1.5 rounded bg-indigo-50 px-1 py-0.5 font-medium text-indigo-700">
                            Local Price
                          </span>
                        )}
                      </div>
                    </div>
                  </div>

                  <div className="mt-2.5 flex items-center justify-between text-xs">
                    {outOfStock ? (
                      <span className="inline-flex items-center gap-1 font-semibold text-rose-600">
                        <AlertTriangle className="h-3.5 w-3.5" />
                        Out of stock in {product.activeRegionCode}
                      </span>
                    ) : product.lowStock ? (
                      <span className="inline-flex items-center gap-1 font-semibold text-amber-600">
                        <AlertTriangle className="h-3.5 w-3.5" />
                        Only {product.regionalAvailableStock} left ({product.warehouseCode})
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 font-semibold text-emerald-600">
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        {product.regionalAvailableStock} in stock ({product.warehouseCode})
                      </span>
                    )}
                  </div>

                  <div className="mt-4 flex gap-2">
                    <button
                      type="button"
                      disabled={outOfStock || addingId === product.id}
                      onClick={() => handleAddToCart(product)}
                      className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-blue-600 px-3 py-2 text-xs font-semibold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:bg-slate-200 disabled:text-slate-400"
                    >
                      <ShoppingBag className="h-3.5 w-3.5" />
                      {outOfStock ? 'Unavailable' : addingId === product.id ? 'Adding...' : 'Add to Cart'}
                    </button>
                    <button
                      type="button"
                      onClick={() => setSelectedProduct(product)}
                      title="Compare across all regions"
                      className="inline-flex items-center justify-center rounded-xl border border-slate-200 px-2.5 py-2 text-xs font-medium text-slate-600 hover:bg-slate-50"
                    >
                      <Layers className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Multi-Region Stock & Price Matrix Modal */}
      {selectedProduct && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="w-full max-w-2xl rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-start justify-between">
              <div>
                <div className="font-mono text-xs text-slate-400">{selectedProduct.sku}</div>
                <h2 className="text-lg font-bold text-slate-900">{selectedProduct.name}</h2>
                <p className="text-xs text-slate-500">Multi-Region Inventory &amp; Price Comparison</p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedProduct(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-4 overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-xs uppercase text-slate-500">
                    <th className="py-2">Region</th>
                    <th className="py-2">Warehouse</th>
                    <th className="py-2">Local Price</th>
                    <th className="py-2">Available</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {selectedProduct.regionalAvailability?.map((ra) => (
                    <tr key={ra.regionCode} className={ra.regionCode === activeRegionCode ? 'bg-blue-50/50' : ''}>
                      <td className="py-2.5 font-semibold text-slate-800">{ra.regionCode}</td>
                      <td className="py-2.5 text-xs text-slate-600">
                        {ra.warehouseCode} · {ra.warehouseCity}
                      </td>
                      <td className="py-2.5 font-bold text-slate-900">
                        {formatMoney(ra.regionalPrice, ra.currencySymbol, ra.currencyCode)}
                      </td>
                      <td className="py-2.5">
                        <span
                          className={`rounded-full px-2 py-0.5 text-xs font-semibold ${
                            ra.availableQuantity <= 0
                              ? 'bg-rose-100 text-rose-700'
                              : ra.lowStock
                              ? 'bg-amber-100 text-amber-700'
                              : 'bg-emerald-100 text-emerald-700'
                          }`}
                        >
                          {ra.availableQuantity} units
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
