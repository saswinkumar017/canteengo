import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import { LoginResponse } from '@/lib/api';

export type UserRole = 'DEVELOPER' | 'CANTEEN_ADMIN' | 'FOODCOURT_ADMIN' | 'CUSTOMER';

interface AuthState {
  userId: number | null;
  role: UserRole | null;
  canteenId: number | null;
  foodcourtId: number | null;
  isDefaultPassword: boolean;
  accessToken: string | null;
  refreshToken: string | null;
  isAuthenticated: boolean;
  
  setUser: (userData: LoginResponse) => void;
  setTokens: (accessToken: string, refreshToken: string) => void;
  logout: () => void;
  clearAuthCookie: () => void;
}

function setAuthCookies(token: string | null, role: string | null, isDefaultPassword: boolean | null) {
  if (typeof document === 'undefined') return;
  
  if (token) {
    document.cookie = `accessToken=${token}; path=/; max-age=86400; SameSite=Lax`;
  } else {
    document.cookie = 'accessToken=; path=/; max-age=0; SameSite=Lax';
  }
  
  if (role) {
    document.cookie = `role=${role}; path=/; max-age=86400; SameSite=Lax`;
  } else {
    document.cookie = 'role=; path=/; max-age=0; SameSite=Lax';
  }
  
  if (isDefaultPassword !== null) {
    document.cookie = `isDefaultPassword=${isDefaultPassword}; path=/; max-age=86400; SameSite=Lax`;
  } else {
    document.cookie = 'isDefaultPassword=; path=/; max-age=0; SameSite=Lax';
  }
}

function clearAllAuthCookies() {
  if (typeof document === 'undefined') return;
  const cookies = ['accessToken', 'role', 'isDefaultPassword', 'refreshToken', 'userId'];
  cookies.forEach(cookie => {
    document.cookie = `${cookie}=; path=/; max-age=0; SameSite=Lax`;
  });
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      userId: null,
      role: null,
      canteenId: null,
      foodcourtId: null,
      isDefaultPassword: false,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,

      setUser: (userData: LoginResponse) => {
        set({
          userId: userData.userId,
          role: userData.role as UserRole,
          canteenId: userData.canteenId,
          foodcourtId: userData.foodcourtId,
          isDefaultPassword: userData.isDefaultPassword,
          accessToken: userData.accessToken,
          refreshToken: userData.refreshToken,
          isAuthenticated: true,
        });
        
        setAuthCookies(userData.accessToken, userData.role, userData.isDefaultPassword);
        document.cookie = `userId=${userData.userId}; path=/; max-age=86400; SameSite=Lax`;
      },

      setTokens: (accessToken: string, refreshToken: string) => {
        set({ accessToken, refreshToken });
        setAuthCookies(accessToken, get().role, get().isDefaultPassword);
      },

      logout: () => {
        const state = get();
        set({
          userId: null,
          role: null,
          canteenId: null,
          foodcourtId: null,
          isDefaultPassword: false,
          accessToken: null,
          refreshToken: null,
          isAuthenticated: false,
        });
        clearAllAuthCookies();
      },

      clearAuthCookie: () => {
        clearAllAuthCookies();
      },
    }),
    {
      name: 'auth-storage',
      partialize: (state) => ({
        userId: state.userId,
        role: state.role,
        canteenId: state.canteenId,
        foodcourtId: state.foodcourtId,
        isDefaultPassword: state.isDefaultPassword,
        accessToken: state.accessToken,
        refreshToken: state.refreshToken,
        isAuthenticated: state.isAuthenticated,
      }),
    }
  )
);

export const getRoleRoute = (role: UserRole | null): string => {
  switch (role) {
    case 'CUSTOMER':
      return '/app';
    case 'FOODCOURT_ADMIN':
      return '/foodcourt';
    case 'CANTEEN_ADMIN':
      return '/admin';
    case 'DEVELOPER':
      return '/developer';
    default:
      return '/login';
  }
};

export const getRoleHomeRoute = (role: UserRole | null): string => {
  switch (role) {
    case 'CUSTOMER':
      return '/app';
    case 'FOODCOURT_ADMIN':
      return '/foodcourt';
    case 'CANTEEN_ADMIN':
      return '/admin';
    case 'DEVELOPER':
      return '/developer';
    default:
      return '/login';
  }
};