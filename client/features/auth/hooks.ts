import { useState, useCallback } from 'react';
import { useRouter } from 'next/navigation';
import { useAuthStore, getRoleRoute } from '@/store/authStore';
import { LoginRequest, LoginResponse, RegisterRequest, RegisterResponse, ResetPasswordRequest, ApiError, getApiErrorMessage } from './api';

interface UseLoginOptions {
  onSuccess?: (data: LoginResponse) => void;
  onError?: (error: string) => void;
}

export function useLogin(options?: UseLoginOptions) {
  const router = useRouter();
  const setUser = useAuthStore((state) => state.setUser);
  
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const login = useCallback(async (credentials: LoginRequest) => {
    setIsLoading(true);
    setError(null);

    try {
      const { data } = await import('./api').then(m => m.login(credentials));
      setUser(data);
      options?.onSuccess?.(data);
      
      if (data.isDefaultPassword) {
        router.push('/reset-password');
      } else {
        const route = getRoleRoute(data.role);
        router.push(route);
      }
    } catch (err) {
      const errorMessage = getApiErrorMessage(err as ApiError);
      setError(errorMessage);
      options?.onError?.(errorMessage);
    } finally {
      setIsLoading(false);
    }
  }, [router, setUser, options]);

  const clearError = useCallback(() => setError(null), []);

  return { login, isLoading, error, clearError };
}

interface UseRegisterOptions {
  onSuccess?: (data: RegisterResponse) => void;
  onError?: (error: string) => void;
}

export function useRegister(options?: UseRegisterOptions) {
  const router = useRouter();
  
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const register = useCallback(async (userData: RegisterRequest) => {
    setIsLoading(true);
    setError(null);
    setSuccess(null);

    try {
      const { data } = await import('./api').then(m => m.register(userData));
      setSuccess(data.message || 'Account created successfully');
      options?.onSuccess?.(data);
      
      setTimeout(() => {
        router.push('/login');
      }, 2000);
    } catch (err) {
      const errorMessage = getApiErrorMessage(err as ApiError);
      setError(errorMessage);
      options?.onError?.(errorMessage);
    } finally {
      setIsLoading(false);
    }
  }, [router, options]);

  const clearError = useCallback(() => setError(null), []);
  const clearSuccess = useCallback(() => setSuccess(null), []);

  return { register, isLoading, error, success, clearError, clearSuccess };
}

interface UseResetPasswordOptions {
  onSuccess?: () => void;
  onError?: (error: string) => void;
}

export function useResetPassword(options?: UseResetPasswordOptions) {
  const router = useRouter();
  const logout = useAuthStore((state) => state.logout);
  
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const resetPassword = useCallback(async (data: ResetPasswordRequest) => {
    setIsLoading(true);
    setError(null);

    try {
      await import('./api').then(m => m.resetPassword(data));
      options?.onSuccess?.();
      logout();
      router.push('/login');
    } catch (err) {
      const errorMessage = getApiErrorMessage(err as ApiError);
      setError(errorMessage);
      options?.onError?.(errorMessage);
    } finally {
      setIsLoading(false);
    }
  }, [router, logout, options]);

  const clearError = useCallback(() => setError(null), []);

  return { resetPassword, isLoading, error, clearError };
}

export function useAuth() {
  const { accessToken, user, isAuthenticated, role, logout } = useAuthStore();
  
  return {
    isAuthenticated,
    accessToken,
    user,
    role,
    logout,
  };
}