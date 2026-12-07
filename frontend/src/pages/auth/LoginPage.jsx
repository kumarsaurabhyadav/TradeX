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

import { loginSchema } from '../../features/auth/authSchemas';

import { useAuth } from '../../features/auth/useAuth';

import { ROUTES } from '../../constants/routes';

import { ROLES } from '../../constants/roles';

import { getApiErrorMessage } from '../../services/api/apiError';

export default function LoginPage() {
  const navigate = useNavigate();

  const {
    login,
    isLoggingIn,
    loginError,
  } = useAuth();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(loginSchema),

    defaultValues: {
      email: '',
      password: '',
    },
  });

  async function onSubmit(data) {
    try {
      const response = await login(data);

      navigate(
        response.role === ROLES.ADMIN
          ? ROUTES.ADMIN
          : ROUTES.DASHBOARD,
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
      title="Welcome back"
      description="Sign in to your TradeX account and continue your trading journey."
    >

      <form
        onSubmit={handleSubmit(onSubmit)}
        className="space-y-5"
        noValidate
      >

        {loginError && (
          <div
            role="alert"
            className="flex items-start gap-3 rounded-lg border border-loss/20 bg-loss/10 p-4 text-sm text-loss"
          >

            <AlertCircle
              size={19}
              className="shrink-0"
            />

            {getApiErrorMessage(loginError)}

          </div>
        )}

        <Input
          label="Email address"
          type="email"
          placeholder="you@example.com"
          autoComplete="email"
          disabled={isLoggingIn}
          error={errors.email?.message}
          {...register('email')}
        />

        <PasswordInput
          label="Password"
          placeholder="Enter your password"
          autoComplete="current-password"
          disabled={isLoggingIn}
          error={errors.password?.message}
          {...register('password')}
        />

        <Button
          type="submit"
          size="lg"
          disabled={isLoggingIn}
          className="w-full"
        >

          {isLoggingIn ? (

            <>
              <LoaderCircle
                size={19}
                className="animate-spin"
              />

              Signing in...
            </>

          ) : (

            <>
              Sign In

              <ArrowRight size={19} />
            </>

          )}

        </Button>

      </form>

      <div className="mt-8 border-t border-border pt-6 text-center text-sm text-text-secondary">

        Don't have an account?{' '}

        <Link
          to={ROUTES.REGISTER}
          className="font-semibold text-primary hover:underline"
        >
          Create account
        </Link>

      </div>

    </AuthLayout>
  );
}