import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  CheckCircle2,
  CreditCard,
  Minus,
  Plus,
  ShoppingBag,
  Tag,
  Trash2,
} from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

const REGIONS = ['North', 'South', 'East', 'West', 'Central'];
const PAYMENT_METHODS = [
  { id: 'UPI', label: 'UPI Instant Pay' },
  { id: 'CARD', label: 'Credit / Debit Card' },
  { id: 'NET_BANKING', label: 'Net Banking' },
  { id: 'WALLET', label: 'Digital Wallet' },
];

export default function CartCheckoutPage() {
  const { user } = useAuth();
  const { items, updateQuantity, removeItem, clearCart, subtotal } = useCart();
  const navigate = useNavigate();

  const [couponInput, setCouponInput] = useState('');
  const [appliedCoupon, setAppliedCoupon] = useState(null);
  const [couponMsg, setCouponMsg] = useState('');

  const [region, setRegion] = useState(user?.region || 'North');
  const [shippingCity, setShippingCity] = useState(user?.city || 'New Delhi');
  const [shippingAddress, setShippingAddress] = useState('14 Connaught Place');
  const [paymentMethod, setPaymentMethod] = useState('UPI');

  const [error, setError] = useState('');
  const [placing, setPlacing] = useState(false);
  const [confirmedOrder, setConfirmedOrder] = useState(null);

  const discount = appliedCoupon?.valid ? Number(appliedCoupon.discountAmount) : 0;
  const taxable = Math.max(0, subtotal - discount);
  const tax = taxable * 0.08;
  const total = taxable + tax;

  const handleApplyCoupon = async () => {
    setCouponMsg('');
    if (!couponInput.trim()) return;
    try {
      const res = await api.get('/coupons/validate', {
        params: { code: couponInput.trim(), subtotal: subtotal.toFixed(2) },
      });
      setAppliedCoupon(res.data);
      setCouponMsg(res.data.message);
    } catch {
      setCouponMsg('Could not validate coupon.');
    }
  };

  const handleCheckout = async (e) => {
    e.preventDefault();
    if (!user) {
      navigate('/login');
      return;
    }
    setError('');
    setPlacing(true);
    try {
      const payload = {
        items: items.map((i) => ({ productId: i.product.id, quantity: i.quantity })),
        region,
        shippingAddress,
        shippingCity,
        paymentMethod,
        couponCode: appliedCoupon?.valid ? appliedCoupon.code : null,
      };
      const res = await api.post('/orders/checkout', payload);
      setConfirmedOrder(res.data);
      clearCart();
    } catch (err) {
      setError(err.response?.data?.message || 'Checkout failed. Please try again.');
    } finally {
      setPlacing(false);
    }
  };

  if (confirmedOrder) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16">
        <div className="rounded-3xl border border-emerald-500/30 bg-slate-900/80 p-8 text-center">
          <CheckCircle2 className="mx-auto h-14 w-14 text-emerald-400" />
          <h1 className="mt-4 text-2xl font-bold text-white">Order Confirmed!</h1>
          <p className="mt-2 text-sm text-slate-300">
            Order <span className="font-semibold text-emerald-300">{confirmedOrder.orderNumber}</span>{' '}
            and Transaction{' '}
            <span className="font-semibold text-cyan-300">{confirmedOrder.transactionRef}</span>{' '}
            have been recorded in PostgreSQL.
          </p>
          <div className="mt-6 rounded-2xl border border-slate-800 bg-slate-950/70 p-4 text-left text-sm">
            <div className="flex justify-between py-1 text-slate-300">
              <span>Region / City</span>
              <span>{confirmedOrder.region} · {confirmedOrder.shippingCity}</span>
            </div>
            <div className="flex justify-between py-1 text-slate-300">
              <span>Payment Method</span>
              <span>{confirmedOrder.paymentMethod} ({confirmedOrder.paymentStatus})</span>
            </div>
            <div className="flex justify-between border-t border-slate-800 pt-2 mt-2 font-bold text-white">
              <span>Total Paid</span>
              <span>${Number(confirmedOrder.totalAmount).toFixed(2)}</span>
            </div>
          </div>
          <div className="mt-6 flex justify-center gap-3">
            <Link
              to="/orders"
              className="rounded-xl bg-emerald-500 px-5 py-2.5 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
            >
              View My Orders
            </Link>
            <Link
              to="/"
              className="rounded-xl border border-slate-700 px-5 py-2.5 text-sm font-semibold text-white hover:bg-slate-800"
            >
              Continue Shopping
            </Link>
          </div>
        </div>
      </div>
    );
  }

  if (items.length === 0) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-20 text-center">
        <ShoppingBag className="mx-auto h-12 w-12 text-slate-600" />
        <h2 className="mt-4 text-xl font-bold text-white">Your cart is empty</h2>
        <p className="mt-2 text-sm text-slate-400">
          Add products from the storefront to place an order.
        </p>
        <Link
          to="/"
          className="mt-6 inline-block rounded-xl bg-emerald-500 px-6 py-2.5 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
        >
          Browse Storefront
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold text-white">Shopping Cart &amp; Checkout</h1>

      <div className="mt-6 grid gap-8 lg:grid-cols-3">
        {/* Cart Items */}
        <div className="space-y-4 lg:col-span-2">
          {items.map(({ product, quantity }) => (
            <div
              key={product.id}
              className="flex flex-col gap-4 rounded-2xl border border-slate-800 bg-slate-900/60 p-4 sm:flex-row sm:items-center sm:justify-between"
            >
              <div className="flex items-center gap-4">
                <img
                  src={product.imageUrl}
                  alt={product.name}
                  className="h-20 w-20 rounded-xl object-cover"
                />
                <div>
                  <p className="text-xs text-emerald-400">{product.categoryName}</p>
                  <h3 className="font-semibold text-white">{product.name}</h3>
                  <p className="text-sm text-slate-400">
                    ${Number(product.unitPrice).toFixed(2)} each
                  </p>
                </div>
              </div>

              <div className="flex items-center justify-between gap-4 sm:justify-end">
                <div className="flex items-center rounded-xl border border-slate-700 bg-slate-950">
                  <button
                    onClick={() => updateQuantity(product.id, quantity - 1)}
                    className="p-2 text-slate-300 hover:text-white"
                  >
                    <Minus className="h-4 w-4" />
                  </button>
                  <span className="px-3 text-sm font-semibold text-white">{quantity}</span>
                  <button
                    onClick={() => updateQuantity(product.id, quantity + 1)}
                    className="p-2 text-slate-300 hover:text-white"
                  >
                    <Plus className="h-4 w-4" />
                  </button>
                </div>

                <span className="w-20 text-right font-bold text-white">
                  ${(Number(product.unitPrice) * quantity).toFixed(2)}
                </span>

                <button
                  onClick={() => removeItem(product.id)}
                  className="rounded-lg p-2 text-slate-400 hover:bg-rose-500/10 hover:text-rose-400"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>

        {/* Checkout Panel */}
        <form
          onSubmit={handleCheckout}
          className="h-fit space-y-5 rounded-2xl border border-slate-800 bg-slate-900/70 p-6"
        >
          <h2 className="text-lg font-bold text-white">Order Summary</h2>

          {/* Promo Code */}
          <div>
            <label className="mb-1.5 flex items-center gap-1.5 text-xs font-medium text-slate-300">
              <Tag className="h-3.5 w-3.5 text-emerald-400" />
              Promo Code (WELCOME10, SAVE15, VIP20)
            </label>
            <div className="flex gap-2">
              <input
                value={couponInput}
                onChange={(e) => setCouponInput(e.target.value)}
                placeholder="WELCOME10"
                className="flex-1 rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white uppercase focus:border-emerald-500 focus:outline-none"
              />
              <button
                type="button"
                onClick={handleApplyCoupon}
                className="rounded-xl border border-slate-700 bg-slate-800 px-3.5 py-2 text-xs font-semibold text-white hover:bg-slate-700"
              >
                Apply
              </button>
            </div>
            {couponMsg && (
              <p className={`mt-1.5 text-xs ${appliedCoupon?.valid ? 'text-emerald-400' : 'text-amber-400'}`}>
                {couponMsg}
              </p>
            )}
          </div>

          <div className="space-y-3 border-t border-slate-800 pt-4">
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs text-slate-400">Sales Region</label>
                <select
                  value={region}
                  onChange={(e) => setRegion(e.target.value)}
                  className="w-full rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
                >
                  {REGIONS.map((r) => (
                    <option key={r} value={r}>{r}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs text-slate-400">City</label>
                <input
                  required
                  value={shippingCity}
                  onChange={(e) => setShippingCity(e.target.value)}
                  className="w-full rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
                />
              </div>
            </div>

            <div>
              <label className="mb-1 block text-xs text-slate-400">Shipping Address</label>
              <input
                required
                value={shippingAddress}
                onChange={(e) => setShippingAddress(e.target.value)}
                className="w-full rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
              />
            </div>

            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-xs text-slate-400">
                <CreditCard className="h-3.5 w-3.5" /> Payment Method
              </label>
              <div className="grid grid-cols-2 gap-2">
                {PAYMENT_METHODS.map((pm) => (
                  <button
                    type="button"
                    key={pm.id}
                    onClick={() => setPaymentMethod(pm.id)}
                    className={`rounded-xl border px-3 py-2 text-xs font-medium transition ${
                      paymentMethod === pm.id
                        ? 'border-emerald-500 bg-emerald-500/15 text-emerald-300'
                        : 'border-slate-800 bg-slate-950 text-slate-300 hover:border-slate-700'
                    }`}
                  >
                    {pm.label}
                  </button>
                ))}
              </div>
            </div>
          </div>

          <div className="space-y-2 border-t border-slate-800 pt-4 text-sm">
            <div className="flex justify-between text-slate-400">
              <span>Subtotal</span>
              <span>${subtotal.toFixed(2)}</span>
            </div>
            {discount > 0 && (
              <div className="flex justify-between text-emerald-400">
                <span>Discount ({appliedCoupon.code})</span>
                <span>-${discount.toFixed(2)}</span>
              </div>
            )}
            <div className="flex justify-between text-slate-400">
              <span>Estimated Tax (8%)</span>
              <span>${tax.toFixed(2)}</span>
            </div>
            <div className="flex justify-between border-t border-slate-800 pt-2 text-base font-bold text-white">
              <span>Total</span>
              <span>${total.toFixed(2)}</span>
            </div>
          </div>

          {error && (
            <div className="rounded-xl border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-300">
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={placing}
            className="w-full rounded-xl bg-emerald-500 py-3 text-sm font-semibold text-slate-950 transition hover:bg-emerald-400 disabled:opacity-50"
          >
            {user
              ? placing
                ? 'Processing Payment...'
                : `Pay $${total.toFixed(2)} & Place Order`
              : 'Sign In to Checkout'}
          </button>
        </form>
      </div>
    </div>
  );
}
