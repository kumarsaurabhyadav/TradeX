import { useForm } from 'react-hook-form';

import { zodResolver } from '@hookform/resolvers/zod';

import {
  Link,
  useNavigate,
} from 'react-router-dom';

import {
  ArrowRight,
  LoaderCircle,
  AlertCircle,
} from 'lucide-react';

import AuthLayout from '../../components/layout/AuthLayout';

import Input from '../../components/ui/Input';

import PasswordInput from '../../components/ui/PasswordInput';

import Button from '../../components/ui/Button';

import { registerSchema } from '../../features/auth/authSchemas';

import { useAuth } from '../../features/auth/useAuth';

import { ROUTES } from '../../constants/routes';

import { getApiErrorMessage } from '../../services/api/apiError';

export default function RegisterPage() {
  const navigate = useNavigate();

  const {
    register: createAccount,
    isRegistering,
    registerError,
  } = useAuth();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(registerSchema),

    defaultValues: {
      fullName: '',
      email: '',
      password: '',
      confirmPassword: '',
    },
  });

  async function onSubmit(data) {
    try {
      await createAccount({
        fullName: data.fullName,

        email: data.email,

        password: data.password,
      });

      navigate(
        ROUTES.DASHBOARD,
        {
          replace: true,
        }
      );
    } catch {
      // Error is handled by useAuth.
    }
  }

  return (
    <AuthLayout
      title="Create your account"
      description="Start exploring the TradeX real-time trading simulator."
    >

      <form
        onSubmit={handleSubmit(onSubmit)}
        className="space-y-5"
        noValidate
      >

        {registerError && (
          <div
            role="alert"
            className="flex items-start gap-3 rounded-lg border border-loss/20 bg-loss/10 p-4 text-sm text-loss"
          >

            <AlertCircle
              size={19}
              className="shrink-0"
            />

            {getApiErrorMessage(registerError)}

          </div>
        )}

        <Input
          label="Full name"
          placeholder="Enter your full name"
          autoComplete="name"
          disabled={isRegistering}
          error={errors.fullName?.message}
          {...register('fullName')}
        />

        <Input
          label="Email address"
          type="email"
          placeholder="you@example.com"
          autoComplete="email"
          disabled={isRegistering}
          error={errors.email?.message}
          {...register('email')}
        />

        <PasswordInput
          label="Password"
          placeholder="Create a password"
          autoComplete="new-password"
          disabled={isRegistering}
          error={errors.password?.message}
          {...register('password')}
        />

        <PasswordInput
          label="Confirm password"
          placeholder="Re-enter your password"
          autoComplete="new-password"
          disabled={isRegistering}
          error={errors.confirmPassword?.message}
          {...register('confirmPassword')}
        />

        <p className="text-xs leading-relaxed text-text-secondary">
          Password must contain 8 to 64 characters.
          This account is for simulated trading only.
        </p>

        <Button
          type="submit"
          size="lg"
          disabled={isRegistering}
          className="w-full"
        >

          {isRegistering ? (

            <>
              <LoaderCircle
                size={19}
                className="animate-spin"
              />

              Creating account...
            </>

          ) : (

            <>
              Create Account

              <ArrowRight size={19} />
            </>

          )}

        </Button>

      </form>

      <div className="mt-8 border-t border-border pt-6 text-center text-sm text-text-secondary">

        Already have an account?{' '}

        <Link
          to={ROUTES.LOGIN}
          className="font-semibold text-primary hover:underline"
        >
          Sign in
        </Link>

      </div>

    </AuthLayout>
  );
}