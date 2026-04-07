import ResetPasswordForm from './reset-password-form';

export default function ResetPasswordPage() {
  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <h1 className="text-2xl font-bold text-slate-900">Reset Password</h1>
          <p className="text-slate-500 mt-1">Your password has expired. Please create a new one.</p>
        </div>
        <ResetPasswordForm />
      </div>
    </div>
  );
}