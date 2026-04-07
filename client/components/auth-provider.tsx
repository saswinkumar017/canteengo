'use client';

import { useEffect } from 'react';
import { useAuthStore } from '@/store/authStore';

export default function AuthProvider({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, role, isDefaultPassword } = useAuthStore();

  useEffect(() => {
    if (isAuthenticated) {
      document.cookie = `userId=${useAuthStore.getState().userId};path=/;max-age=86400`;
      document.cookie = `role=${role || ''};path=/;max-age=86400`;
      document.cookie = `isDefaultPassword=${isDefaultPassword};path=/;max-age=86400`;
    } else {
      const cookies = ['userId', 'role', 'isDefaultPassword', 'accessToken'];
      cookies.forEach(cookie => {
        document.cookie = `${cookie}=;path=/;expires=Thu, 01 Jan 1970 00:00:00 GMT`;
      });
    }
  }, [isAuthenticated, role, isDefaultPassword]);

  return <>{children}</>;
}