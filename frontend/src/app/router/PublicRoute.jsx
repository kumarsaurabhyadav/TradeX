import {
  Navigate,
  Outlet,
} from 'react-router-dom';

import { useAppSelector } from '../../hooks/useAppSelector';

import { ROUTES } from '../../constants/routes';

import { ROLES } from '../../constants/roles';

import { isTokenExpired } from '../../features/auth/authSession';

export default function PublicRoute() {
  const {
    isAuthenticated,
    accessToken,
    user,
  } = useAppSelector(
    (state) => state.auth
  );

  if (
    isAuthenticated &&
    accessToken &&
    !isTokenExpired(accessToken)
  ) {
    return (
      <Navigate
        to={
          user?.role === ROLES.ADMIN
            ? ROUTES.ADMIN
            : ROUTES.DASHBOARD
        }
        replace
      />
    );
  }

  return <Outlet />;
}