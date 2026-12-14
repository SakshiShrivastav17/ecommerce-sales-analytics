import { useEffect, useState } from 'react';
import {
  Area,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ComposedChart,
  Legend,
  Line,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  Award,
  Code2,
  Copy,
  Database,
  DollarSign,
  Download,
  FileSpreadsheet,
  Globe2,
  Repeat,
  TrendingUp,
  Users,
} from 'lucide-react';
import api from '../api/client';

const COLORS = ['#10b981', '#06b6d4', '#6366f1', '#f59e0b', '#ec4899'];

const TIER_BADGE = {
  VIP: 'bg-amber-500/15 text-amber-300 border-amber-500/40',
  Loyal: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/40',
  Repeat: 'bg-cyan-500/15 text-cyan-300 border-cyan-500/40',
  'One-Time': 'bg-slate-700/40 text-slate-300 border-slate-600/40',
};

export default function AnalyticsDashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState('overview');
  const [exporting, setExporting] = useState(false);
  const [copiedId, setCopiedId] = useState(null);

  useEffect(() => {
    api
      .get('/analytics/dashboard')
      .then((res) => setData(res.data))
      .finally(() => setLoading(false));
  }, []);

  const downloadExcel = async () => {
    setExporting(true);
    try {
      const res = await api.get('/analytics/export/excel', { responseType: 'blob' });
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', 'novacart-sales-customer-analytics.xlsx');
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } finally {
      setExporting(false);
    }
  };

  const downloadCsv = (rows, filename) => {
    if (!rows?.length) return;
    const headers = Object.keys(rows[0]);
    const csv = [
      headers.join(','),
      ...rows.map((r) => headers.map((h) => JSON.stringify(r[h] ?? '')).join(',')),
    ].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    URL.revokeObjectURL(url);
  };

  const copySql = (id, sql) => {
    navigator.clipboard.writeText(sql);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 1500);
  };

  if (loading || !data) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6">
        <div className="h-96 animate-pulse rounded-3xl bg-slate-900" />
      </div>
    );
  }

  const {
    summary,
    monthlyTrends,
    topProducts,
    highValueCustomers,
    repeatPurchaseBehavior,
    regionalPerformance,
    paymentMethods,
    sqlShowcase,
  } = data;

  const tabs = [
    { id: 'overview', label: 'Revenue & Regional' },
    { id: 'products', label: 'Top Products' },
    { id: 'customers', label: 'High-Value Customers & Repeat' },
    { id: 'sql', label: 'PostgreSQL SQL Explorer' },
  ];

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      {/* Header */}
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 text-xs font-semibold text-emerald-300">
            <Database className="h-3.5 w-3.5" />
            PostgreSQL Native SQL Analytics · CTEs, Window Functions &amp; CASE
          </span>
          <h1 className="mt-2 text-2xl font-bold text-white sm:text-3xl">
            E-Commerce Sales &amp; Customer Analytics
          </h1>
          <p className="mt-1 text-sm text-slate-400">
            Live business intelligence computed from relational orders, order_items, products,
            customers, and sales_transactions tables.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <button
            onClick={downloadExcel}
            disabled={exporting}
            className="flex items-center gap-2 rounded-xl bg-emerald-500 px-4 py-2.5 text-sm font-semibold text-slate-950 shadow-lg shadow-emerald-500/20 hover:bg-emerald-400 disabled:opacity-50"
          >
            <FileSpreadsheet className="h-4 w-4" />
            {exporting ? 'Generating .xlsx...' : 'Export Excel (.xlsx)'}
          </button>
          <button
            onClick={() => downloadCsv(highValueCustomers, 'novacart-customer-ltv.csv')}
            className="flex items-center gap-2 rounded-xl border border-slate-700 bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white hover:bg-slate-800"
          >
            <Download className="h-4 w-4" />
            CSV Export
          </button>
        </div>
      </div>

      {/* Executive KPI Cards */}
      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <KpiCard
          icon={<DollarSign className="h-5 w-5 text-emerald-400" />}
          label="Gross Revenue"
          value={`$${Number(summary.grossRevenue).toLocaleString()}`}
          sub={`Profit: $${Number(summary.grossProfit).toLocaleString()} (${summary.profitMarginPct}%)`}
        />
        <KpiCard
          icon={<TrendingUp className="h-5 w-5 text-cyan-400" />}
          label="Total Orders"
          value={summary.totalOrders}
          sub={`${summary.totalUnitsSold} total units sold`}
        />
        <KpiCard
          icon={<Award className="h-5 w-5 text-amber-400" />}
          label="Average Order Value"
          value={`$${Number(summary.averageOrderValue).toFixed(2)}`}
          sub="Across completed orders"
        />
        <KpiCard
          icon={<Users className="h-5 w-5 text-indigo-400" />}
          label="Active Buyers"
          value={summary.totalCustomers}
          sub={`${summary.repeatCustomers} repeat purchasers`}
        />
        <KpiCard
          icon={<Repeat className="h-5 w-5 text-pink-400" />}
          label="Repeat Purchase Rate"
          value={`${summary.repeatPurchaseRatePct}%`}
          sub="Customers with 2+ orders"
        />
      </div>

      {/* Navigation Tabs */}
      <div className="mt-8 flex flex-wrap gap-2 border-b border-slate-800 pb-3">
        {tabs.map((t) => (
          <button
            key={t.id}
            onClick={() => setActiveTab(t.id)}
            className={`rounded-xl px-4 py-2 text-sm font-semibold transition ${
              activeTab === t.id
                ? 'bg-emerald-500 text-slate-950'
                : 'bg-slate-900 text-slate-300 hover:bg-slate-800'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Tab 1: Overview (Monthly Trends + Regional + Payment Methods) */}
      {activeTab === 'overview' && (
        <div className="mt-6 space-y-6">
          <div className="grid gap-6 lg:grid-cols-3">
            {/* Monthly Revenue Trends Chart */}
            <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5 lg:col-span-2">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-base font-bold text-white">
                    Monthly Revenue Trends &amp; Cumulative Growth
                  </h2>
                  <p className="text-xs text-slate-400">
                    Computed via CTE + LAG() MoM growth + SUM() OVER running total
                  </p>
                </div>
              </div>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <ComposedChart data={monthlyTrends}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                    <XAxis dataKey="monthKey" stroke="#94a3b8" fontSize={12} />
                    <YAxis stroke="#94a3b8" fontSize={12} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: '#0f172a',
                        borderColor: '#334155',
                        borderRadius: '12px',
                      }}
                    />
                    <Legend />
                    <Bar dataKey="revenue" name="Monthly Revenue ($)" fill="#10b981" radius={[6, 6, 0, 0]} />
                    <Line
                      type="monotone"
                      dataKey="cumulativeRevenue"
                      name="Cumulative Revenue ($)"
                      stroke="#06b6d4"
                      strokeWidth={2.5}
                      dot={{ r: 4 }}
                    />
                  </ComposedChart>
                </ResponsiveContainer>
              </div>
            </div>

            {/* Regional Sales Share Pie */}
            <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
              <h2 className="text-base font-bold text-white">Regional Revenue Share</h2>
              <p className="text-xs text-slate-400">
                Top category identified per region via ROW_NUMBER()
              </p>
              <div className="mt-2 h-60">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={regionalPerformance}
                      dataKey="totalRevenue"
                      nameKey="region"
                      innerRadius={52}
                      outerRadius={82}
                      paddingAngle={3}
                    >
                      {regionalPerformance.map((_, idx) => (
                        <Cell key={idx} fill={COLORS[idx % COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip
                      contentStyle={{
                        backgroundColor: '#0f172a',
                        borderColor: '#334155',
                        borderRadius: '12px',
                      }}
                    />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* Monthly Trend Table & Regional Performance Table */}
          <div className="grid gap-6 lg:grid-cols-2">
            <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
              <h3 className="mb-3 text-sm font-bold text-white">Monthly MoM Breakdown</h3>
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-800 text-slate-400">
                  <tr>
                    <th className="pb-2">Month</th>
                    <th className="pb-2">Orders</th>
                    <th className="pb-2">Revenue</th>
                    <th className="pb-2">AOV</th>
                    <th className="pb-2">MoM %</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {monthlyTrends.map((m) => (
                    <tr key={m.monthKey}>
                      <td className="py-2.5 font-mono text-white">{m.monthKey}</td>
                      <td className="py-2.5 text-slate-300">{m.totalOrders}</td>
                      <td className="py-2.5 font-semibold text-emerald-300">
                        ${Number(m.revenue).toFixed(2)}
                      </td>
                      <td className="py-2.5 text-slate-300">${Number(m.avgOrderValue).toFixed(2)}</td>
                      <td className="py-2.5">
                        {m.momGrowthPct === null ? (
                          <span className="text-slate-500">—</span>
                        ) : (
                          <span
                            className={
                              m.momGrowthPct >= 0 ? 'text-emerald-400' : 'text-rose-400'
                            }
                          >
                            {m.momGrowthPct >= 0 ? '+' : ''}
                            {m.momGrowthPct}%
                          </span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
              <div className="mb-3 flex items-center justify-between">
                <h3 className="flex items-center gap-2 text-sm font-bold text-white">
                  <Globe2 className="h-4 w-4 text-cyan-400" />
                  Regional Sales Performance
                </h3>
              </div>
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-800 text-slate-400">
                  <tr>
                    <th className="pb-2">Region</th>
                    <th className="pb-2">Orders</th>
                    <th className="pb-2">Revenue</th>
                    <th className="pb-2">Share %</th>
                    <th className="pb-2">Top Category</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {regionalPerformance.map((r) => (
                    <tr key={r.region}>
                      <td className="py-2.5 font-semibold text-white">{r.region}</td>
                      <td className="py-2.5 text-slate-300">{r.totalOrders}</td>
                      <td className="py-2.5 font-semibold text-emerald-300">
                        ${Number(r.totalRevenue).toFixed(2)}
                      </td>
                      <td className="py-2.5 text-slate-300">{r.revenueSharePct}%</td>
                      <td className="py-2.5">
                        <span className="rounded-md bg-slate-800 px-2 py-0.5 text-cyan-300">
                          {r.topCategory}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>

              <div className="mt-5 border-t border-slate-800 pt-4">
                <p className="mb-2 text-xs font-semibold text-slate-400">
                  Payment Method Mix (`sales_transactions`)
                </p>
                <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
                  {paymentMethods.map((pm) => (
                    <div
                      key={pm.paymentMethod}
                      className="rounded-xl border border-slate-800 bg-slate-950/60 p-2.5"
                    >
                      <p className="text-[11px] font-semibold text-slate-400">
                        {pm.paymentMethod}
                      </p>
                      <p className="mt-0.5 text-sm font-bold text-white">
                        {pm.volumeSharePct}%
                      </p>
                      <p className="text-[11px] text-emerald-400">
                        {pm.transactionCount} txns
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Tab 2: Top Products */}
      {activeTab === 'products' && (
        <div className="mt-6 space-y-6">
          <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
            <h2 className="text-base font-bold text-white">
              Top-Performing Products (Revenue vs. Gross Profit)
            </h2>
            <p className="text-xs text-slate-400">
              Ranked using DENSE_RANK() OVER (ORDER BY total_revenue DESC) &amp; CASE margin tiers
            </p>
            <div className="mt-4 h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={topProducts.slice(0, 8)}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="sku" stroke="#94a3b8" fontSize={12} />
                  <YAxis stroke="#94a3b8" fontSize={12} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: '#0f172a',
                      borderColor: '#334155',
                      borderRadius: '12px',
                    }}
                  />
                  <Legend />
                  <Bar dataKey="totalRevenue" name="Revenue ($)" fill="#10b981" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="grossProfit" name="Gross Profit ($)" fill="#6366f1" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="border-b border-slate-800 text-slate-400">
                <tr>
                  <th className="pb-3">Rank</th>
                  <th className="pb-3">Product</th>
                  <th className="pb-3">Category</th>
                  <th className="pb-3">Units</th>
                  <th className="pb-3">Revenue</th>
                  <th className="pb-3">Profit</th>
                  <th className="pb-3">Margin</th>
                  <th className="pb-3">Share</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70">
                {topProducts.map((p) => (
                  <tr key={p.sku}>
                    <td className="py-3 font-mono font-bold text-emerald-400">#{p.revenueRank}</td>
                    <td className="py-3">
                      <p className="font-semibold text-white">{p.productName}</p>
                      <p className="text-xs text-slate-400">{p.sku}</p>
                    </td>
                    <td className="py-3 text-slate-300">{p.categoryName}</td>
                    <td className="py-3 text-slate-200">{p.unitsSold}</td>
                    <td className="py-3 font-semibold text-white">
                      ${Number(p.totalRevenue).toFixed(2)}
                    </td>
                    <td className="py-3 text-emerald-300">
                      ${Number(p.grossProfit).toFixed(2)}
                    </td>
                    <td className="py-3">
                      <span className="rounded-full bg-slate-800 px-2.5 py-0.5 text-xs text-cyan-300">
                        {p.marginPct}% · {p.marginTier}
                      </span>
                    </td>
                    <td className="py-3 text-slate-300">{p.revenueSharePct}%</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 3: High-Value Customers & Repeat Purchase Behavior */}
      {activeTab === 'customers' && (
        <div className="mt-6 space-y-6">
          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
              <h2 className="text-base font-bold text-white">
                Repeat Purchase Behavior &amp; Order Cadence
              </h2>
              <p className="text-xs text-slate-400">
                Computed with LAG(ordered_at) OVER (PARTITION BY customer_id) + CASE buckets
              </p>
              <div className="mt-4 h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={repeatPurchaseBehavior}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                    <XAxis dataKey="frequencyBucket" stroke="#94a3b8" fontSize={11} />
                    <YAxis stroke="#94a3b8" fontSize={12} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: '#0f172a',
                        borderColor: '#334155',
                        borderRadius: '12px',
                      }}
                    />
                    <Bar dataKey="bucketRevenue" name="Bucket Revenue ($)" fill="#06b6d4" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
              <h3 className="mb-3 text-base font-bold text-white">Retention Cohort Metrics</h3>
              <table className="w-full text-left text-xs sm:text-sm">
                <thead className="border-b border-slate-800 text-slate-400">
                  <tr>
                    <th className="pb-2">Frequency Bucket</th>
                    <th className="pb-2">Buyers</th>
                    <th className="pb-2">Revenue</th>
                    <th className="pb-2">Share</th>
                    <th className="pb-2">Avg Cadence</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {repeatPurchaseBehavior.map((b) => (
                    <tr key={b.frequencyBucket}>
                      <td className="py-3 font-semibold text-white">{b.frequencyBucket}</td>
                      <td className="py-3 text-slate-300">{b.customerCount}</td>
                      <td className="py-3 font-semibold text-emerald-300">
                        ${Number(b.bucketRevenue).toFixed(2)}
                      </td>
                      <td className="py-3 text-slate-300">{b.revenueSharePct}%</td>
                      <td className="py-3 text-cyan-300">
                        {b.avgDaysBetweenOrders > 0 ? `${b.avgDaysBetweenOrders} days` : 'N/A'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
            <h3 className="mb-3 text-base font-bold text-white">
              High-Value Customers Leaderboard (RANK() + Subquery LTV Benchmark)
            </h3>
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="border-b border-slate-800 text-slate-400">
                <tr>
                  <th className="pb-3">Rank</th>
                  <th className="pb-3">Customer</th>
                  <th className="pb-3">Region / City</th>
                  <th className="pb-3">Orders</th>
                  <th className="pb-3">Total Spend</th>
                  <th className="pb-3">AOV</th>
                  <th className="pb-3">Segment</th>
                  <th className="pb-3">Benchmark</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70">
                {highValueCustomers.map((c) => (
                  <tr key={c.customerId}>
                    <td className="py-3 font-mono font-bold text-emerald-400">#{c.valueRank}</td>
                    <td className="py-3">
                      <p className="font-semibold text-white">{c.fullName}</p>
                      <p className="text-xs text-slate-400">{c.email}</p>
                    </td>
                    <td className="py-3 text-slate-300">
                      {c.region} · {c.city}
                    </td>
                    <td className="py-3 text-slate-200">{c.orderCount}</td>
                    <td className="py-3 font-semibold text-white">
                      ${Number(c.totalSpent).toFixed(2)}
                    </td>
                    <td className="py-3 text-slate-300">${Number(c.avgOrderValue).toFixed(2)}</td>
                    <td className="py-3">
                      <span
                        className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                          TIER_BADGE[c.customerTier] || ''
                        }`}
                      >
                        {c.customerTier}
                      </span>
                    </td>
                    <td className="py-3 text-xs text-slate-300">{c.ltvBenchmark}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 4: PostgreSQL SQL Explorer */}
      {activeTab === 'sql' && (
        <div className="mt-6 space-y-5">
          {sqlShowcase.map((q) => (
            <div
              key={q.id}
              className="rounded-2xl border border-slate-800 bg-slate-900/70 p-5"
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <Code2 className="h-4 w-4 text-emerald-400" />
                    <h3 className="text-base font-bold text-white">{q.title}</h3>
                  </div>
                  <p className="mt-1 text-xs font-medium text-cyan-300">{q.sqlFeatures}</p>
                  <p className="mt-1 text-xs text-slate-400">{q.businessInsight}</p>
                </div>
                <button
                  onClick={() => copySql(q.id, q.sql)}
                  className="flex items-center gap-1.5 rounded-xl border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-semibold text-slate-200 hover:border-emerald-500"
                >
                  <Copy className="h-3.5 w-3.5" />
                  {copiedId === q.id ? 'Copied!' : 'Copy SQL'}
                </button>
              </div>
              <pre className="mt-4 overflow-x-auto rounded-xl border border-slate-800 bg-slate-950 p-4 font-mono text-xs leading-relaxed text-emerald-200">
                <code>{q.sql}</code>
              </pre>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function KpiCard({ icon, label, value, sub }) {
  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-4">
      <div className="flex items-center justify-between">
        <span className="text-xs font-medium text-slate-400">{label}</span>
        {icon}
      </div>
      <p className="mt-2 text-2xl font-bold text-white">{value}</p>
      <p className="mt-1 text-xs text-slate-400">{sub}</p>
    </div>
  );
}
