import { ShieldAlert } from 'lucide-react';

import { Link } from 'react-router-dom';

import { ROUTES } from '../../constants/routes';

import { ROLES } from '../../constants/roles';

import { useAppSelector } from '../../hooks/useAppSelector';

export default function ForbiddenPage() {
  const user = useAppSelector(
    (state) => state.auth.user
  );

  return (
    <div className="flex min-h-100 flex-col items-center justify-center text-center">

      <ShieldAlert
        size={64}
        className="text-loss"
      />

      <h1 className="mt-6 text-7xl font-bold">
        403
      </h1>

      <h2 className="mt-4 text-2xl font-semibold">
        Access Denied
      </h2>

      <p className="mt-3 max-w-sm text-text-secondary">
        You do not have permission to access this resource.
      </p>

      <Link
        to={
          user?.role === ROLES.ADMIN
            ? ROUTES.ADMIN
            : ROUTES.DASHBOARD
        }
        className="mt-6 rounded-lg bg-primary px-6 py-3 font-semibold text-background"
      >
        Back to Dashboard
      </Link>

    </div>
  );
}