import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Heart,
  LogOut,
  Package,
  ShieldCheck,
  ShoppingBag,
  ShoppingCart,
  User,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const { itemCount } = useCart();
  const navigate = useNavigate();

  const navClass = ({ isActive }) =>
    `flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition ${
      isActive
        ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30'
        : 'text-slate-300 hover:text-white hover:bg-slate-800/70'
    }`;

  return (
    <header className="sticky top-0 z-40 border-b border-slate-800/80 bg-slate-950/90 backdrop-blur-md">
      <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 sm:px-6">
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-emerald-400 to-cyan-500 text-slate-950 shadow-lg shadow-emerald-500/20">
            <ShoppingBag className="h-5 w-5" />
          </div>
          <div>
            <span className="text-lg font-bold tracking-tight text-white">NovaCart</span>
            <span className="ml-2 hidden rounded-md bg-slate-800 px-2 py-0.5 text-[11px] font-medium text-emerald-300 sm:inline-block">
              Commerce + PostgreSQL BI
            </span>
          </div>
        </Link>

        <nav className="flex items-center gap-1 sm:gap-2">
          <NavLink to="/" end className={navClass}>
            <ShoppingBag className="h-4 w-4" />
            <span className="hidden md:inline">Storefront</span>
          </NavLink>

          {user && (
            <>
              <NavLink to="/orders" className={navClass}>
                <Package className="h-4 w-4" />
                <span className="hidden md:inline">My Orders</span>
              </NavLink>
              <NavLink to="/wishlist" className={navClass}>
                <Heart className="h-4 w-4" />
                <span className="hidden md:inline">Wishlist</span>
              </NavLink>
            </>
          )}

          {isAdmin && (
            <>
              <NavLink to="/analytics" className={navClass}>
                <BarChart3 className="h-4 w-4" />
                <span>SQL Analytics</span>
              </NavLink>
              <NavLink to="/admin" className={navClass}>
                <ShieldCheck className="h-4 w-4" />
                <span className="hidden lg:inline">Admin</span>
              </NavLink>
            </>
          )}

          <NavLink
            to="/cart"
            className={({ isActive }) =>
              `relative flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition ${
                isActive
                  ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30'
                  : 'text-slate-300 hover:text-white hover:bg-slate-800/70'
              }`
            }
          >
            <ShoppingCart className="h-4 w-4" />
            <span className="hidden sm:inline">Cart</span>
            {itemCount > 0 && (
              <span className="ml-0.5 rounded-full bg-emerald-500 px-1.5 py-0.2 text-[11px] font-bold text-slate-950">
                {itemCount}
              </span>
            )}
          </NavLink>

          {user ? (
            <div className="ml-2 flex items-center gap-2 border-l border-slate-800 pl-3">
              <div className="hidden text-right lg:block">
                <p className="text-xs font-semibold text-white">{user.fullName}</p>
                <p className="text-[11px] text-slate-400">
                  {user.role} · {user.region}
                </p>
              </div>
              <button
                onClick={() => {
                  logout();
                  navigate('/login');
                }}
                title="Sign out"
                className="rounded-lg border border-slate-800 bg-slate-900 p-2 text-slate-300 hover:border-slate-700 hover:text-white"
              >
                <LogOut className="h-4 w-4" />
              </button>
            </div>
          ) : (
            <Link
              to="/login"
              className="ml-2 flex items-center gap-1.5 rounded-lg bg-emerald-500 px-3.5 py-1.5 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
            >
              <User className="h-4 w-4" />
              <span>Sign In</span>
            </Link>
          )}
        </nav>
      </div>
    </header>
  );
}
