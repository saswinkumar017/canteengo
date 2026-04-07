'use client';

import { useEffect, useState } from 'react';
import Card from '@/components/ui/card';
import { PageLoader } from '@/components/ui/loader';
import { useAuthStore } from '@/store/authStore';

export default function DeveloperDashboard() {
  const { role } = useAuthStore();
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(false);
  }, []);

  if (loading) return <PageLoader />;

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="bg-white border-b border-slate-200">
        <div className="max-w-6xl mx-auto px-4 py-4">
          <h1 className="text-xl font-bold text-slate-900">Developer Dashboard</h1>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-4 py-6">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-4 mb-8">
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Colleges</p>
            <p className="text-2xl font-bold text-slate-900">-</p>
          </Card>
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Canteens</p>
            <p className="text-2xl font-bold text-slate-900">-</p>
          </Card>
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Foodcourts</p>
            <p className="text-2xl font-bold text-slate-900">-</p>
          </Card>
          <Card className="p-6">
            <p className="text-sm text-slate-500 mb-1">Total Orders</p>
            <p className="text-2xl font-bold text-slate-900">-</p>
          </Card>
        </div>

        <Card className="p-6">
          <h2 className="text-lg font-semibold text-slate-900 mb-4">System Management</h2>
          <div className="grid grid-cols-2 md:grid-cols-3 gap-3">
            <a href="/developer/colleges" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
              <span className="block text-sm font-medium text-slate-700">Manage Colleges</span>
            </a>
            <a href="/developer/canteens" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
              <span className="block text-sm font-medium text-slate-700">Manage Canteens</span>
            </a>
            <a href="/developer/foodcourts" className="p-4 rounded-lg bg-slate-100 hover:bg-slate-200 text-center">
              <span className="block text-sm font-medium text-slate-700">Manage Foodcourts</span>
            </a>
          </div>
        </Card>
      </main>
    </div>
  );
}