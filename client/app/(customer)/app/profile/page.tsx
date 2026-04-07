'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Card, { CardContent } from '@/components/ui/card';
import Button from '@/components/ui/button';
import { User, LogOut, Settings, ChevronRight } from 'lucide-react';
import { useAuthStore } from '@/store/authStore';

export default function ProfilePage() {
  const router = useRouter();
  const { userId, role, logout } = useAuthStore();
  const [isLoading, setIsLoading] = useState(false);

  const handleLogout = async () => {
    setIsLoading(true);
    try {
      const refreshToken = useAuthStore.getState().refreshToken;
      if (refreshToken) {
        await fetch('http://localhost:8080/api/v1/auth/logout', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken }),
        }).catch(() => {});
      }
    } finally {
      logout();
      router.push('/login');
    }
  };

  const roleLabels: Record<string, string> = {
    CUSTOMER: 'Customer',
    FOODCOURT_ADMIN: 'Foodcourt Admin',
    CANTEEN_ADMIN: 'Canteen Admin',
    DEVELOPER: 'Developer',
  };

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="bg-white border-b border-slate-200">
        <div className="max-w-4xl mx-auto px-4 py-8">
          <div className="flex items-center gap-4">
            <div className="w-16 h-16 rounded-full bg-emerald-100 flex items-center justify-center">
              <User className="w-8 h-8 text-emerald-600" />
            </div>
            <div>
              <h1 className="text-xl font-bold text-slate-900">User</h1>
              <p className="text-sm text-slate-500">{roleLabels[role || '']}</p>
              <p className="text-xs text-slate-400">ID: {userId}</p>
            </div>
          </div>
        </div>
      </div>

      <main className="max-w-4xl mx-auto px-4 py-4">
        <Card className="overflow-hidden">
          <CardContent className="p-0">
            <div className="divide-y divide-slate-100">
              <button className="w-full flex items-center justify-between p-4 hover:bg-slate-50 transition-colors">
                <span className="text-slate-700">Account Settings</span>
                <ChevronRight className="w-5 h-5 text-slate-400" />
              </button>
              <button className="w-full flex items-center justify-between p-4 hover:bg-slate-50 transition-colors">
                <span className="text-slate-700">Notifications</span>
                <ChevronRight className="w-5 h-5 text-slate-400" />
              </button>
              <button className="w-full flex items-center justify-between p-4 hover:bg-slate-50 transition-colors">
                <span className="text-slate-700">Payment Methods</span>
                <ChevronRight className="w-5 h-5 text-slate-400" />
              </button>
              <button className="w-full flex items-center justify-between p-4 hover:bg-slate-50 transition-colors">
                <span className="text-slate-700">Help & Support</span>
                <ChevronRight className="w-5 h-5 text-slate-400" />
              </button>
            </div>
          </CardContent>
        </Card>

        <div className="mt-6">
          <Button
            variant="outline"
            className="w-full"
            onClick={handleLogout}
            isLoading={isLoading}
          >
            <LogOut className="w-4 h-4 mr-2" />
            Sign Out
          </Button>
        </div>

        <p className="text-center text-xs text-slate-400 mt-6">
          CanteenGo v1.0.0
        </p>
      </main>
    </div>
  );
}