import {
  Navigate,
  Outlet,
} from 'react-router-dom';

import { useAppSelector } from '../../hooks/useAppSelector';

import { ROUTES } from '../../constants/routes';

export default function RoleRoute({
  allowedRoles,
}) {
  const user = useAppSelector(
    (state) => state.auth.user
  );

  if (!user) {
    return (
      <Navigate
        to={ROUTES.LOGIN}
        replace
      />
    );
  }

  if (!allowedRoles.includes(user.role)) {
    return (
      <Navigate
        to={ROUTES.FORBIDDEN}
        replace
      />
    );
  }

  return <Outlet />;
}