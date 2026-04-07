'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Input from '@/components/ui/input';
import Button from '@/components/ui/button';
import Card from '@/components/ui/card';
import Alert from '@/components/ui/alert';
import { api, LoginRequest, LoginResponse } from '@/lib/api';
import { useAuthStore, getRoleRoute } from '@/store/authStore';

export default function LoginPage() {
  const router = useRouter();
  const setUser = useAuthStore((state) => state.setUser);
  
  const [formData, setFormData] = useState<LoginRequest>({
    email: '',
    password: '',
  });
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setIsLoading(true);

    try {
      const { data: response } = await api.post<LoginResponse>('/auth/login', formData);
      setUser(response);
      
      if (response.isDefaultPassword) {
        router.push('/reset-password');
      } else {
        const route = getRoleRoute(response.role);
        router.push(route);
      }
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'Login failed. Please check your credentials.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <h1 className="text-2xl font-bold text-slate-900">CanteenGo</h1>
          <p className="text-slate-500 mt-1">Sign in to continue</p>
        </div>

        <Card variant="elevated" className="p-6">
          {error && (
            <Alert type="error" message={error} className="mb-4" onClose={() => setError('')} />
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Email"
              name="email"
              type="email"
              placeholder="Enter your email"
              value={formData.email}
              onChange={handleChange}
              required
              autoComplete="email"
            />

            <Input
              label="Password"
              name="password"
              type="password"
              placeholder="Enter your password"
              value={formData.password}
              onChange={handleChange}
              required
              autoComplete="current-password"
            />

            <Button
              type="submit"
              variant="primary"
              className="w-full"
              isLoading={isLoading}
            >
              Sign In
            </Button>
          </form>

          <div className="mt-4 pt-4 border-t border-slate-200 text-center">
            <p className="text-sm text-slate-500">
              Don&apos;t have an account?{' '}
              <a href="/register" className="text-emerald-600 hover:underline font-medium">
                Register here
              </a>
            </p>
          </div>
        </Card>
      </div>
    </div>
  );
}