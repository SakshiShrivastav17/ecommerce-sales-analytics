import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Package, RotateCcw } from 'lucide-react';
import api from '../api/client';
import { useCart } from '../context/CartContext';

const STATUS_BADGE = {
  PENDING: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  CONFIRMED: 'bg-cyan-500/15 text-cyan-300 border-cyan-500/30',
  SHIPPED: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30',
  DELIVERED: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  CANCELLED: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
};

export default function OrdersPage() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const { addItem } = useCart();
  const navigate = useNavigate();

  useEffect(() => {
    api
      .get('/orders/my')
      .then((res) => setOrders(res.data))
      .finally(() => setLoading(false));
  }, []);

  const handleBuyAgain = async (order) => {
    const res = await api.get('/products');
    const catalogMap = new Map(res.data.map((p) => [p.id, p]));
    order.items.forEach((item) => {
      const product = catalogMap.get(item.productId);
      if (product && product.stockQuantity > 0) {
        addItem(product, item.quantity);
      }
    });
    navigate('/cart');
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-white">My Orders &amp; Receipts</h1>
          <p className="text-sm text-slate-400">
            Track fulfillment status and reorder past purchases in one click.
          </p>
        </div>
        <Link
          to="/"
          className="rounded-xl border border-slate-700 px-4 py-2 text-xs font-semibold text-white hover:bg-slate-800"
        >
          Shop More
        </Link>
      </div>

      {loading ? (
        <div className="mt-8 space-y-4">
          {[...Array(3)].map((_, i) => (
            <div key={i} className="h-36 animate-pulse rounded-2xl bg-slate-900" />
          ))}
        </div>
      ) : orders.length === 0 ? (
        <div className="mt-12 rounded-2xl border border-slate-800 bg-slate-900/50 p-12 text-center">
          <Package className="mx-auto h-10 w-10 text-slate-600" />
          <p className="mt-3 text-slate-400">You haven&apos;t placed any orders yet.</p>
        </div>
      ) : (
        <div className="mt-6 space-y-5">
          {orders.map((order) => (
            <div
              key={order.id}
              className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5"
            >
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 pb-4">
                <div>
                  <div className="flex items-center gap-2.5">
                    <span className="font-mono text-sm font-bold text-white">
                      {order.orderNumber}
                    </span>
                    <span
                      className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${
                        STATUS_BADGE[order.status] || 'bg-slate-800 text-slate-300'
                      }`}
                    >
                      {order.status}
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-slate-400">
                    {new Date(order.orderedAt).toLocaleDateString()} · {order.region} Region (
                    {order.shippingCity}) · {order.paymentMethod} ({order.transactionRef})
                  </p>
                </div>

                <div className="flex items-center gap-4">
                  <div className="text-right">
                    <p className="text-xs text-slate-400">Total Paid</p>
                    <p className="text-lg font-bold text-white">
                      ${Number(order.totalAmount).toFixed(2)}
                    </p>
                  </div>
                  <button
                    onClick={() => handleBuyAgain(order)}
                    className="flex items-center gap-1.5 rounded-xl border border-emerald-500/30 bg-emerald-500/10 px-3 py-2 text-xs font-semibold text-emerald-300 hover:bg-emerald-500 hover:text-slate-950"
                  >
                    <RotateCcw className="h-3.5 w-3.5" />
                    Buy Again
                  </button>
                </div>
              </div>

              <div className="mt-4 grid gap-3 sm:grid-cols-2">
                {order.items.map((item) => (
                  <div
                    key={item.id}
                    className="flex items-center justify-between rounded-xl border border-slate-800/80 bg-slate-950/60 p-3"
                  >
                    <div className="flex items-center gap-3">
                      <img
                        src={item.imageUrl}
                        alt={item.productName}
                        className="h-12 w-12 rounded-lg object-cover"
                      />
                      <div>
                        <p className="text-sm font-medium text-white">{item.productName}</p>
                        <p className="text-xs text-slate-400">
                          Qty {item.quantity} × ${Number(item.unitPrice).toFixed(2)}
                        </p>
                      </div>
                    </div>
                    <span className="text-sm font-semibold text-slate-200">
                      ${Number(item.lineTotal).toFixed(2)}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
