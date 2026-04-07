'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { ShoppingBag } from 'lucide-react';
import BottomNav from '@/components/layout/bottom-nav';
import { useAuthStore } from '@/store/authStore';
import { useCartStore } from '@/store/cartStore';

export default function CustomerLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const { userId } = useAuthStore();
  const itemCount = useCartStore((state) => state.getItemCount());

  const isOnCartPage = pathname === '/app/cart';
  const isOnOrdersPage = pathname.startsWith('/app/orders');
  const isOnProfilePage = pathname.startsWith('/app/profile');

  return (
    <div className="min-h-screen bg-slate-50 pb-16">
      {!isOnCartPage && !isOnOrdersPage && !isOnProfilePage && (
        <header className="bg-white border-b border-slate-200 sticky top-0 z-10">
          <div className="max-w-4xl mx-auto px-4 py-4 flex justify-between items-center">
            <Link href="/app" className="text-xl font-bold text-slate-900">
              CanteenGo
            </Link>
            <Link
              href="/app/cart"
              className="relative w-10 h-10 rounded-full bg-slate-100 flex items-center justify-center text-slate-600 hover:bg-slate-200 transition-colors"
            >
              <ShoppingBag className="w-5 h-5" />
              {itemCount > 0 && (
                <span className="absolute -top-1 -right-1 bg-emerald-600 text-white text-xs w-5 h-5 rounded-full flex items-center justify-center font-medium">
                  {itemCount > 9 ? '9+' : itemCount}
                </span>
              )}
            </Link>
          </div>
        </header>
      )}
      
      {children}
      
      <BottomNav />
    </div>
  );
}