import { useEffect, useState } from 'react';
import { PackageCheck, PlusCircle } from 'lucide-react';
import api from '../api/client';

const STATUSES = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'];

export default function AdminConsolePage() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [orders, setOrders] = useState([]);
  const [form, setForm] = useState({
    sku: '',
    name: '',
    categoryId: '',
    description: '',
    unitPrice: '',
    costPrice: '',
    stockQuantity: '25',
    imageUrl: 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80',
    featured: false,
    active: true,
  });
  const [msg, setMsg] = useState('');

  const loadAll = async () => {
    const [catRes, prodRes, ordRes] = await Promise.all([
      api.get('/categories'),
      api.get('/products', { params: { includeInactive: true } }),
      api.get('/orders'),
    ]);
    setCategories(catRes.data);
    setProducts(prodRes.data);
    setOrders(ordRes.data);
    if (!form.categoryId && catRes.data.length > 0) {
      setForm((f) => ({ ...f, categoryId: String(catRes.data[0].id) }));
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    setMsg('');
    try {
      await api.post('/products', {
        ...form,
        categoryId: Number(form.categoryId),
        unitPrice: Number(form.unitPrice),
        costPrice: Number(form.costPrice),
        stockQuantity: Number(form.stockQuantity),
      });
      setMsg('Product added to catalog!');
      setForm({
        ...form,
        sku: '',
        name: '',
        description: '',
        unitPrice: '',
        costPrice: '',
      });
      loadAll();
    } catch (err) {
      setMsg(err.response?.data?.message || 'Failed to add product.');
    }
  };

  const handleStatusChange = async (orderId, status) => {
    await api.patch(`/orders/${orderId}/status`, { status });
    setOrders((prev) => prev.map((o) => (o.id === orderId ? { ...o, status } : o)));
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 space-y-8">
      <div>
        <h1 className="text-2xl font-bold text-white">Store &amp; Order Admin Console</h1>
        <p className="text-sm text-slate-400">
          Add catalog products and manage customer order fulfillment statuses.
        </p>
      </div>

      {/* Add Product Form */}
      <form
        onSubmit={handleCreateProduct}
        className="rounded-2xl border border-slate-800 bg-slate-900/60 p-6 space-y-4"
      >
        <div className="flex items-center gap-2 text-base font-bold text-white">
          <PlusCircle className="h-5 w-5 text-emerald-400" />
          Add New Product
        </div>
        {msg && <p className="text-sm text-emerald-400">{msg}</p>}
        <div className="grid gap-4 sm:grid-cols-3">
          <input
            required
            placeholder="SKU (e.g. NC-EL-199)"
            value={form.sku}
            onChange={(e) => setForm({ ...form, sku: e.target.value })}
            className="rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
          />
          <input
            required
            placeholder="Product Name"
            value={form.name}
            onChange={(e) => setForm({ ...form, name: e.target.value })}
            className="rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
          />
          <select
            value={form.categoryId}
            onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
            className="rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
          >
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
          <input
            required
            type="number"
            step="0.01"
            placeholder="Unit Price ($)"
            value={form.unitPrice}
            onChange={(e) => setForm({ ...form, unitPrice: e.target.value })}
            className="rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
          />
          <input
            required
            type="number"
            step="0.01"
            placeholder="Cost Price ($)"
            value={form.costPrice}
            onChange={(e) => setForm({ ...form, costPrice: e.target.value })}
            className="rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
          />
          <input
            required
            type="number"
            placeholder="Stock Qty"
            value={form.stockQuantity}
            onChange={(e) => setForm({ ...form, stockQuantity: e.target.value })}
            className="rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
          />
        </div>
        <input
          required
          placeholder="Description"
          value={form.description}
          onChange={(e) => setForm({ ...form, description: e.target.value })}
          className="w-full rounded-xl border border-slate-800 bg-slate-950 px-3 py-2 text-sm text-white"
        />
        <button
          type="submit"
          className="rounded-xl bg-emerald-500 px-5 py-2.5 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
        >
          Save Product
        </button>
      </form>

      {/* Order Fulfillment Table */}
      <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/60 p-6">
        <div className="mb-4 flex items-center gap-2 text-base font-bold text-white">
          <PackageCheck className="h-5 w-5 text-cyan-400" />
          Customer Orders ({orders.length})
        </div>
        <table className="w-full text-left text-xs sm:text-sm">
          <thead className="border-b border-slate-800 text-slate-400">
            <tr>
              <th className="pb-3">Order #</th>
              <th className="pb-3">Customer</th>
              <th className="pb-3">Region</th>
              <th className="pb-3">Total</th>
              <th className="pb-3">Payment</th>
              <th className="pb-3">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-800/70">
            {orders.slice(0, 20).map((o) => (
              <tr key={o.id}>
                <td className="py-3 font-mono font-semibold text-white">{o.orderNumber}</td>
                <td className="py-3 text-slate-300">{o.customerName}</td>
                <td className="py-3 text-slate-300">{o.region}</td>
                <td className="py-3 font-semibold text-emerald-300">
                  ${Number(o.totalAmount).toFixed(2)}
                </td>
                <td className="py-3 text-slate-400">{o.paymentMethod}</td>
                <td className="py-3">
                  <select
                    value={o.status}
                    onChange={(e) => handleStatusChange(o.id, e.target.value)}
                    className="rounded-lg border border-slate-700 bg-slate-950 px-2.5 py-1 text-xs text-white"
                  >
                    {STATUSES.map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Inventory Snapshot */}
      <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/60 p-6">
        <h3 className="mb-3 text-base font-bold text-white">Catalog Inventory ({products.length})</h3>
        <table className="w-full text-left text-xs sm:text-sm">
          <thead className="border-b border-slate-800 text-slate-400">
            <tr>
              <th className="pb-2">SKU</th>
              <th className="pb-2">Name</th>
              <th className="pb-2">Category</th>
              <th className="pb-2">Price</th>
              <th className="pb-2">Cost</th>
              <th className="pb-2">Stock</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-800/70">
            {products.map((p) => (
              <tr key={p.id}>
                <td className="py-2.5 font-mono text-slate-300">{p.sku}</td>
                <td className="py-2.5 font-medium text-white">{p.name}</td>
                <td className="py-2.5 text-slate-400">{p.categoryName}</td>
                <td className="py-2.5 text-white">${Number(p.unitPrice).toFixed(2)}</td>
                <td className="py-2.5 text-slate-400">${Number(p.costPrice).toFixed(2)}</td>
                <td className="py-2.5 text-emerald-300">{p.stockQuantity}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
