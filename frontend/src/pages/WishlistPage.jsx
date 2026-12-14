import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Heart, ShoppingCart, Trash2 } from 'lucide-react';
import api from '../api/client';
import { useCart } from '../context/CartContext';

export default function WishlistPage() {
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const { addItem } = useCart();

  const load = () => {
    setLoading(true);
    api
      .get('/wishlist')
      .then((res) => setProducts(res.data))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const remove = async (id) => {
    await api.post(`/wishlist/${id}/toggle`);
    setProducts((prev) => prev.filter((p) => p.id !== id));
  };

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold text-white">Saved Wishlist</h1>
      <p className="text-sm text-slate-400">Move saved items straight into your cart anytime.</p>

      {loading ? (
        <div className="mt-8 grid gap-6 sm:grid-cols-3">
          {[...Array(3)].map((_, i) => (
            <div key={i} className="h-64 animate-pulse rounded-2xl bg-slate-900" />
          ))}
        </div>
      ) : products.length === 0 ? (
        <div className="mt-12 rounded-2xl border border-slate-800 bg-slate-900/50 p-12 text-center">
          <Heart className="mx-auto h-10 w-10 text-slate-600" />
          <p className="mt-3 text-slate-400">Your wishlist is empty.</p>
          <Link
            to="/"
            className="mt-4 inline-block rounded-xl bg-emerald-500 px-5 py-2 text-sm font-semibold text-slate-950"
          >
            Explore Storefront
          </Link>
        </div>
      ) : (
        <div className="mt-6 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {products.map((p) => (
            <div
              key={p.id}
              className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/60"
            >
              <img src={p.imageUrl} alt={p.name} className="h-44 w-full object-cover" />
              <div className="p-4">
                <p className="text-xs text-emerald-400">{p.categoryName}</p>
                <h3 className="mt-1 font-semibold text-white">{p.name}</h3>
                <p className="mt-1 text-lg font-bold text-white">
                  ${Number(p.unitPrice).toFixed(2)}
                </p>
                <div className="mt-4 flex gap-2">
                  <button
                    onClick={() => {
                      addItem(p, 1);
                      remove(p.id);
                    }}
                    className="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-emerald-500 py-2 text-xs font-semibold text-slate-950 hover:bg-emerald-400"
                  >
                    <ShoppingCart className="h-3.5 w-3.5" />
                    Move to Cart
                  </button>
                  <button
                    onClick={() => remove(p.id)}
                    className="rounded-xl border border-slate-700 p-2 text-slate-400 hover:text-rose-400"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
