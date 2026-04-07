'use client';

import { useEffect, useState } from 'react';
import Card from '@/components/ui/card';
import { PageLoader } from '@/components/ui/loader';
import { useAuthStore } from '@/store/authStore';

export default function FoodcourtDashboard() {
  const { role, foodcourtId } = useAuthStore();
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(false);
  }, []);

  if (loading) return <PageLoader />;

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="bg-white border-b border-slate-200">
        <div className="max-w-6xl mx-auto px-4 py-4">
          <h1 className="text-xl font-bold text-slate-900">Foodcourt Dashboard</h1>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-4 py-6">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-8">
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Live Orders</p>
            <p className="text-2xl font-bold text-slate-900">0</p>
          </Card>
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Ready</p>
            <p className="text-2xl font-bold text-emerald-600">0</p>
          </Card>
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Pending</p>
            <p className="text-2xl font-bold text-amber-600">0</p>
          </Card>
        </div>

        <Card className="p-6">
          <h2 className="text-lg font-semibold text-slate-900 mb-4">Quick Actions</h2>
          <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
            <a href="/foodcourt/orders" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
              <span className="block text-sm font-medium text-slate-700">View Orders</span>
            </a>
            <a href="/foodcourt/qr" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
              <span className="block text-sm font-medium text-slate-700">QR Scanner</span>
            </a>
            <a href="/foodcourt/pos" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
              <span className="block text-sm font-medium text-slate-700">POS Order</span>
            </a>
          </div>
        </Card>
      </main>
    </div>
  );
}