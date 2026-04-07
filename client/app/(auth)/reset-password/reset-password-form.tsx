'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Input from '@/components/ui/input';
import Button from '@/components/ui/button';
import Card from '@/components/ui/card';
import Alert from '@/components/ui/alert';
import { api, ResetPasswordRequest } from '@/lib/api';
import { useAuthStore, getRoleRoute } from '@/store/authStore';

export default function ResetPasswordForm() {
  const router = useRouter();
  const { role, logout } = useAuthStore();
  
  const [formData, setFormData] = useState<ResetPasswordRequest>({
    currentPassword: '',
    newPassword: '',
  });
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (formData.newPassword !== confirmPassword) {
      setError('Passwords do not match');
      return;
    }

    if (formData.newPassword.length < 6) {
      setError('Password must be at least 6 characters');
      return;
    }

    setIsLoading(true);

    try {
      await api.post('/auth/password/reset', formData);
      setSuccess('Password reset successful. Redirecting...');
      
      setTimeout(() => {
        const route = getRoleRoute(role);
        router.push(route);
      }, 1500);
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'Failed to reset password.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleLogout = () => {
    logout();
    router.push('/login');
  };

  return (
    <Card variant="elevated" className="p-6">
      {error && (
        <Alert type="error" message={error} className="mb-4" onClose={() => setError('')} />
      )}
      
      {success && (
        <Alert type="success" message={success} className="mb-4" onClose={() => setSuccess('')} />
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        <Input
          label="Current Password"
          name="currentPassword"
          type="password"
          placeholder="Enter current password"
          value={formData.currentPassword}
          onChange={handleChange}
          required
        />

        <Input
          label="New Password"
          name="newPassword"
          type="password"
          placeholder="Enter new password"
          value={formData.newPassword}
          onChange={handleChange}
          required
          helperText="Must be at least 6 characters"
        />

        <Input
          label="Confirm New Password"
          type="password"
          placeholder="Confirm new password"
          value={confirmPassword}
          onChange={(e) => setConfirmPassword(e.target.value)}
          required
        />

        <div className="flex gap-3">
          <Button
            type="submit"
            variant="primary"
            className="flex-1"
            isLoading={isLoading}
          >
            Reset Password
          </Button>
          
          <Button
            type="button"
            variant="outline"
            onClick={handleLogout}
          >
            Logout
          </Button>
        </div>
      </form>

      <div className="mt-4 pt-4 border-t border-slate-200 text-center">
        <p className="text-sm text-slate-500">
          Remember your password?{' '}
          <button onClick={handleLogout} className="text-emerald-600 hover:underline font-medium">
            Sign in
          </button>
        </p>
      </div>
    </Card>
  );
}