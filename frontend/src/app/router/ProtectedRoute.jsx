import {
  Navigate,
  Outlet,
} from 'react-router-dom';

import { useAppSelector } from '../../hooks/useAppSelector';

import { ROUTES } from '../../constants/routes';

import { isTokenExpired } from '../../features/auth/authSession';

export default function ProtectedRoute() {
  const {
    isAuthenticated,
    accessToken,
  } = useAppSelector(
    (state) => state.auth
  );

  if (
    !isAuthenticated ||
    !accessToken ||
    isTokenExpired(accessToken)
  ) {
    return (
      <Navigate
        to={ROUTES.LOGIN}
        replace
      />
    );
  }

  return <Outlet />;
}