'use client';

import { useEffect, useState } from 'react';
import Card from '@/components/ui/card';
import { PageLoader } from '@/components/ui/loader';
import { useAuthStore } from '@/store/authStore';

export default function AdminDashboard() {
  const { role, canteenId } = useAuthStore();
  const [stats, setStats] = useState({ orders: 0, revenue: 0, pending: 0 });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(false);
  }, []);

  if (loading) return <PageLoader />;

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="bg-white border-b border-slate-200">
        <div className="max-w-6xl mx-auto px-4 py-4">
          <h1 className="text-xl font-bold text-slate-900">
            {role === 'CANTEEN_ADMIN' ? 'Canteen Admin' : role === 'FOODCOURT_ADMIN' ? 'Foodcourt Admin' : 'Developer'}
          </h1>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-4 py-6">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-8">
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Total Orders</p>
            <p className="text-2xl font-bold text-slate-900">{stats.orders}</p>
          </Card>
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Revenue</p>
            <p className="text-2xl font-bold text-slate-900">₹{stats.revenue.toLocaleString()}</p>
          </Card>
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Pending</p>
            <p className="text-2xl font-bold text-amber-600">{stats.pending}</p>
          </Card>
        </div>

        <Card className="p-6">
          <h2 className="text-lg font-semibold text-slate-900 mb-4">Quick Actions</h2>
          <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
            {role === 'CANTEEN_ADMIN' && (
              <>
                <a href="/admin/foodcourts" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Foodcourts</span>
                </a>
                <a href="/admin/categories" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Categories</span>
                </a>
                <a href="/admin/foods" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Foods</span>
                </a>
                <a href="/admin/orders" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Orders</span>
                </a>
              </>
            )}
            {role === 'FOODCOURT_ADMIN' && (
              <>
                <a href="/foodcourt/orders" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Live Orders</span>
                </a>
                <a href="/foodcourt/qr" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">QR Verify</span>
                </a>
                <a href="/foodcourt/pos" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">POS Order</span>
                </a>
              </>
            )}
            {role === 'DEVELOPER' && (
              <>
                <a href="/developer/colleges" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Colleges</span>
                </a>
                <a href="/developer/canteens" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Canteens</span>
                </a>
                <a href="/developer/foodcourts" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
                  <span className="block text-sm font-medium text-slate-700">Foodcourts</span>
                </a>
              </>
            )}
          </div>
        </Card>
      </main>
    </div>
  );
}