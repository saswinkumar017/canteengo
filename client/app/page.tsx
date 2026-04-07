'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { useAuthStore } from '@/store/authStore';

export default function Home() {
  const router = useRouter();
  const { isAuthenticated, role, isDefaultPassword } = useAuthStore();

  useEffect(() => {
    if (!isAuthenticated) {
      router.push('/login');
    } else if (isDefaultPassword) {
      router.push('/reset-password');
    } else {
      const roleRoutes: Record<string, string> = {
        CUSTOMER: '/app',
        FOODCOURT_ADMIN: '/foodcourt',
        CANTEEN_ADMIN: '/admin',
        DEVELOPER: '/developer',
      };
      router.push(roleRoutes[role || ''] || '/login');
    }
  }, [isAuthenticated, role, isDefaultPassword, router]);

  return (
    <div className="min-h-screen flex items-center justify-center">
      <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-emerald-600"></div>
    </div>
  );
}