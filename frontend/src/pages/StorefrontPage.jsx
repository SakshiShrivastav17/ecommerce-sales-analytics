import { useEffect, useState } from 'react';
import {
  Check,
  Heart,
  Search,
  ShoppingCart,
  SlidersHorizontal,
  Sparkles,
  Star,
  X,
} from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export default function StorefrontPage() {
  const { user } = useAuth();
  const { addItem } = useCart();

  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [wishlistIds, setWishlistIds] = useState(new Set());
  const [loading, setLoading] = useState(true);

  const [search, setSearch] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');
  const [sort, setSort] = useState('featured');
  const [addedId, setAddedId] = useState(null);

  const [activeProduct, setActiveProduct] = useState(null);
  const [reviewForm, setReviewForm] = useState({ rating: 5, comment: '' });
  const [reviewMsg, setReviewMsg] = useState('');

  useEffect(() => {
    api.get('/categories').then((res) => setCategories(res.data)).catch(() => {});
  }, []);

  useEffect(() => {
    if (user) {
      api
        .get('/wishlist')
        .then((res) => setWishlistIds(new Set(res.data.map((p) => p.id))))
        .catch(() => {});
    } else {
      setWishlistIds(new Set());
    }
  }, [user]);

  useEffect(() => {
    setLoading(true);
    const params = {};
    if (search.trim()) params.search = search.trim();
    if (selectedCategory) params.category = selectedCategory;
    if (sort && sort !== 'featured') params.sort = sort;

    api
      .get('/products', { params })
      .then((res) => setProducts(res.data))
      .finally(() => setLoading(false));
  }, [search, selectedCategory, sort]);

  const handleAddToCart = (product) => {
    addItem(product, 1);
    setAddedId(product.id);
    setTimeout(() => setAddedId(null), 1200);
  };

  const handleToggleWishlist = async (productId) => {
    if (!user) {
      alert('Please sign in to save items to your wishlist.');
      return;
    }
    const res = await api.post(`/wishlist/${productId}/toggle`);
    setWishlistIds((prev) => {
      const next = new Set(prev);
      if (res.data.wishlisted) next.add(productId);
      else next.delete(productId);
      return next;
    });
  };

  const openDetail = async (id) => {
    setReviewMsg('');
    const res = await api.get(`/products/${id}`);
    setActiveProduct(res.data);
  };

  const submitReview = async (e) => {
    e.preventDefault();
    if (!activeProduct) return;
    try {
      await api.post(`/products/${activeProduct.id}/reviews`, reviewForm);
      const updated = await api.get(`/products/${activeProduct.id}`);
      setActiveProduct(updated.data);
      setReviewForm({ rating: 5, comment: '' });
      setReviewMsg('Review saved!');
    } catch (err) {
      setReviewMsg(err.response?.data?.message || 'Could not save review');
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      {/* Hero Banner */}
      <section className="relative overflow-hidden rounded-3xl border border-slate-800 bg-gradient-to-br from-slate-900 via-slate-900 to-emerald-950/60 p-7 sm:p-10">
        <div className="max-w-2xl">
          <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 text-xs font-semibold text-emerald-300">
            <Sparkles className="h-3.5 w-3.5" />
            Live Orders Feed PostgreSQL Sales &amp; Cohort Analytics
          </span>
          <h1 className="mt-4 text-3xl font-bold tracking-tight text-white sm:text-4xl">
            Curated Gear for Modern Work &amp; Everyday Performance
          </h1>
          <p className="mt-3 text-sm leading-relaxed text-slate-300 sm:text-base">
            Every purchase updates inventory, records a relational{' '}
            <code className="rounded bg-slate-800 px-1.5 py-0.5 text-emerald-300">
              sales_transactions
            </code>{' '}
            ledger entry, and powers real-time SQL revenue, LTV, and regional insights. Use promo{' '}
            <span className="font-semibold text-emerald-300">WELCOME10</span> or{' '}
            <span className="font-semibold text-emerald-300">VIP20</span> at checkout.
          </p>
        </div>
      </section>

      {/* Search & Filters */}
      <section className="mt-8 flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div className="flex flex-wrap items-center gap-2">
          <button
            onClick={() => setSelectedCategory('')}
            className={`rounded-full px-4 py-1.5 text-xs font-semibold transition ${
              selectedCategory === ''
                ? 'bg-emerald-500 text-slate-950'
                : 'border border-slate-800 bg-slate-900 text-slate-300 hover:border-slate-700'
            }`}
          >
            All Categories
          </button>
          {categories.map((c) => (
            <button
              key={c.id}
              onClick={() => setSelectedCategory(c.slug)}
              className={`rounded-full px-4 py-1.5 text-xs font-semibold transition ${
                selectedCategory === c.slug
                  ? 'bg-emerald-500 text-slate-950'
                  : 'border border-slate-800 bg-slate-900 text-slate-300 hover:border-slate-700'
              }`}
            >
              {c.name}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="relative flex-1 sm:w-64 sm:flex-none">
            <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-500" />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search products or SKU..."
              className="w-full rounded-xl border border-slate-800 bg-slate-900 py-2 pl-9 pr-3 text-sm text-white placeholder-slate-500 focus:border-emerald-500 focus:outline-none"
            />
          </div>

          <div className="flex items-center gap-2 rounded-xl border border-slate-800 bg-slate-900 px-3 py-2">
            <SlidersHorizontal className="h-4 w-4 text-slate-400" />
            <select
              value={sort}
              onChange={(e) => setSort(e.target.value)}
              className="bg-transparent text-sm text-slate-200 focus:outline-none"
            >
              <option value="featured" className="bg-slate-900">Featured</option>
              <option value="best_selling" className="bg-slate-900">Best Selling</option>
              <option value="price_asc" className="bg-slate-900">Price: Low to High</option>
              <option value="price_desc" className="bg-slate-900">Price: High to Low</option>
              <option value="rating" className="bg-slate-900">Top Rated</option>
            </select>
          </div>
        </div>
      </section>

      {/* Product Grid */}
      {loading ? (
        <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {[...Array(8)].map((_, i) => (
            <div key={i} className="h-80 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/60" />
          ))}
        </div>
      ) : products.length === 0 ? (
        <div className="mt-12 rounded-2xl border border-slate-800 bg-slate-900/50 p-12 text-center text-slate-400">
          No products matched your search criteria.
        </div>
      ) : (
        <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {products.map((product) => {
            const isWishlisted = wishlistIds.has(product.id);
            return (
              <div
                key={product.id}
                className="group flex flex-col overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/60 transition hover:border-emerald-500/40"
              >
                <div
                  onClick={() => openDetail(product.id)}
                  className="relative h-48 cursor-pointer overflow-hidden bg-slate-800"
                >
                  <img
                    src={product.imageUrl}
                    alt={product.name}
                    className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
                  />
                  {product.featured && (
                    <span className="absolute left-3 top-3 rounded-full bg-emerald-500 px-2.5 py-0.5 text-[11px] font-bold text-slate-950">
                      Featured
                    </span>
                  )}
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleToggleWishlist(product.id);
                    }}
                    className="absolute right-3 top-3 rounded-full bg-slate-950/80 p-2 text-slate-300 transition hover:text-rose-400"
                    title="Toggle Wishlist"
                  >
                    <Heart
                      className={`h-4 w-4 ${isWishlisted ? 'fill-rose-500 text-rose-500' : ''}`}
                    />
                  </button>
                </div>

                <div className="flex flex-1 flex-col justify-between p-4">
                  <div>
                    <div className="flex items-center justify-between text-xs text-slate-400">
                      <span>{product.categoryName}</span>
                      <span className="flex items-center gap-1 text-amber-400">
                        <Star className="h-3.5 w-3.5 fill-amber-400" />
                        {product.averageRating}
                      </span>
                    </div>
                    <h3
                      onClick={() => openDetail(product.id)}
                      className="mt-1.5 cursor-pointer text-base font-semibold text-white hover:text-emerald-300"
                    >
                      {product.name}
                    </h3>
                    <p className="mt-1 line-clamp-2 text-xs text-slate-400">
                      {product.description}
                    </p>
                  </div>

                  <div className="mt-4 pt-3 border-t border-slate-800/80">
                    <div className="flex items-center justify-between">
                      <div>
                        <span className="text-lg font-bold text-white">
                          ${Number(product.unitPrice).toFixed(2)}
                        </span>
                        <p className="text-[11px] text-slate-400">
                          {product.unitsSold} sold · {product.stockQuantity} in stock
                        </p>
                      </div>

                      <button
                        type="button"
                        disabled={product.stockQuantity === 0}
                        onClick={() => handleAddToCart(product)}
                        className={`flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-semibold transition ${
                          addedId === product.id
                            ? 'bg-emerald-400 text-slate-950'
                            : 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30 hover:bg-emerald-500 hover:text-slate-950'
                        } disabled:opacity-40`}
                      >
                        {addedId === product.id ? (
                          <>
                            <Check className="h-3.5 w-3.5" />
                            Added
                          </>
                        ) : (
                          <>
                            <ShoppingCart className="h-3.5 w-3.5" />
                            Add
                          </>
                        )}
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Product Detail Modal */}
      {activeProduct && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm">
          <div className="max-h-[90vh] w-full max-w-3xl overflow-y-auto rounded-3xl border border-slate-800 bg-slate-900 p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <div>
                <span className="text-xs font-semibold uppercase tracking-wider text-emerald-400">
                  {activeProduct.categoryName} · {activeProduct.sku}
                </span>
                <h2 className="mt-1 text-2xl font-bold text-white">{activeProduct.name}</h2>
              </div>
              <button
                onClick={() => setActiveProduct(null)}
                className="rounded-lg border border-slate-800 p-2 text-slate-400 hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-5 grid gap-6 md:grid-cols-2">
              <img
                src={activeProduct.imageUrl}
                alt={activeProduct.name}
                className="h-64 w-full rounded-2xl object-cover"
              />
              <div className="flex flex-col justify-between space-y-4">
                <div>
                  <p className="text-sm leading-relaxed text-slate-300">
                    {activeProduct.description}
                  </p>
                  <div className="mt-4 flex items-center gap-4 text-sm">
                    <span className="text-2xl font-bold text-white">
                      ${Number(activeProduct.unitPrice).toFixed(2)}
                    </span>
                    <span className="rounded-full bg-slate-800 px-3 py-1 text-xs text-slate-300">
                      {activeProduct.stockQuantity} in stock
                    </span>
                    <span className="flex items-center gap-1 text-amber-400">
                      <Star className="h-4 w-4 fill-amber-400" />
                      {activeProduct.averageRating} ({activeProduct.reviewCount} reviews)
                    </span>
                  </div>
                </div>

                <button
                  onClick={() => handleAddToCart(activeProduct)}
                  className="flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-500 py-3 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
                >
                  <ShoppingCart className="h-4 w-4" />
                  Add to Cart
                </button>
              </div>
            </div>

            {/* Reviews Section */}
            <div className="mt-8 border-t border-slate-800 pt-6">
              <h3 className="text-base font-semibold text-white">Customer Reviews</h3>

              {user && (
                <form onSubmit={submitReview} className="mt-4 flex flex-col gap-3 rounded-2xl border border-slate-800 bg-slate-950/60 p-4 sm:flex-row">
                  <select
                    value={reviewForm.rating}
                    onChange={(e) => setReviewForm({ ...reviewForm, rating: Number(e.target.value) })}
                    className="rounded-xl border border-slate-800 bg-slate-900 px-3 py-2 text-sm text-white"
                  >
                    {[5, 4, 3, 2, 1].map((n) => (
                      <option key={n} value={n}>{n} Stars</option>
                    ))}
                  </select>
                  <input
                    required
                    value={reviewForm.comment}
                    onChange={(e) => setReviewForm({ ...reviewForm, comment: e.target.value })}
                    placeholder="Share your experience with this product..."
                    className="flex-1 rounded-xl border border-slate-800 bg-slate-900 px-3 py-2 text-sm text-white focus:border-emerald-500 focus:outline-none"
                  />
                  <button
                    type="submit"
                    className="rounded-xl bg-emerald-500 px-4 py-2 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
                  >
                    Post
                  </button>
                </form>
              )}
              {reviewMsg && <p className="mt-2 text-xs text-emerald-400">{reviewMsg}</p>}

              <div className="mt-4 space-y-3">
                {activeProduct.reviews?.length ? (
                  activeProduct.reviews.map((r) => (
                    <div key={r.id} className="rounded-xl border border-slate-800 bg-slate-950/50 p-3.5">
                      <div className="flex items-center justify-between">
                        <span className="text-sm font-semibold text-white">{r.customerName}</span>
                        <span className="flex items-center gap-1 text-xs text-amber-400">
                          <Star className="h-3.5 w-3.5 fill-amber-400" />
                          {r.rating}/5
                        </span>
                      </div>
                      <p className="mt-1 text-sm text-slate-300">{r.comment}</p>
                    </div>
                  ))
                ) : (
                  <p className="text-sm text-slate-500">No reviews yet. Be the first to review!</p>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
