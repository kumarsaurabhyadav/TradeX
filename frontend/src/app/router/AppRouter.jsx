import { lazy, Suspense } from 'react';

import {
  Routes,
  Route,
  Navigate,
} from 'react-router-dom';

import { ROUTES } from '../../constants/routes';
import { ROLES } from '../../constants/roles';

import AppLayout from '../../components/layout/AppLayout';

import ProtectedRoute from './ProtectedRoute';
import PublicRoute from './PublicRoute';
import RoleRoute from './RoleRoute';


// ==============================
// Lazy-loaded pages
// ==============================

const DashboardPage = lazy(() =>
  import('../../pages/dashboard/DashboardPage')
);

const LoginPage = lazy(() =>
  import('../../pages/auth/LoginPage')
);

const RegisterPage = lazy(() =>
  import('../../pages/auth/RegisterPage')
);

const NotFoundPage = lazy(() =>
  import('../../pages/errors/NotFoundPage')
);

const ForbiddenPage = lazy(() =>
  import('../../pages/errors/ForbiddenPage')
);

const AdminDashboardPage = lazy(() =>
  import('../../pages/admin/AdminDashboardPage')
);

const MarketPage = lazy(() =>
  import('../../pages/market/MarketPage')
);

const TradingPage = lazy(() =>
  import('../../pages/trading/TradingPage')
);

const OrdersPage = lazy(() =>
  import('../../pages/orders/OrdersPage')
);


const PortfolioPage = lazy(() =>
  import('../../pages/portfolio/PortfolioPage')
);

const TradesPage = lazy(() =>
  import('../../pages/trades/TradesPage')
);

const WalletPage = lazy(() =>
  import('../../pages/wallet/WalletPage')
);

const AdminUsersPage = lazy(() =>
  import('../../pages/admin/AdminUsersPage')
);

const AdminStocksPage = lazy(() =>
  import('../../pages/admin/AdminStocksPage')
);

const AdminOrdersPage = lazy(() =>
  import('../../pages/admin/AdminOrdersPage')
);

const AdminTradesPage = lazy(() =>
  import('../../pages/admin/AdminTradesPage')
);

const AdminWalletsPage = lazy(() =>
  import('../../pages/admin/AdminWalletsPage')
);

const AdminWalletDetailsPage = lazy(() =>
  import('../../pages/admin/AdminWalletDetailsPage')
);

const AdminAuditLogsPage = lazy(() =>
  import('../../pages/admin/AdminAuditLogsPage')
);


// ==============================
// Page loading fallback
// ==============================

function PageLoader() {
  return (
    <div
      role="status"
      className="flex min-h-[400px] flex-col items-center justify-center gap-4"
    >
      <div className="h-9 w-9 animate-spin rounded-full border-4 border-primary/20 border-t-primary" />

      <p className="text-sm text-text-secondary">
        Loading TradeX...
      </p>
    </div>
  );
}


// ==============================
// Application router
// ==============================

export default function AppRouter() {
  return (
    <Suspense fallback={<PageLoader />}>

      <Routes>

        <Route
          path={ROUTES.HOME}
          element={
            <Navigate
              to={ROUTES.LOGIN}
              replace
            />
          }
        />

        {/* PUBLIC AUTHENTICATION ROUTES */}

        <Route element={<PublicRoute />}>

          <Route
            path={ROUTES.LOGIN}
            element={<LoginPage />}
          />

          <Route
            path={ROUTES.REGISTER}
            element={<RegisterPage />}
          />

        </Route>


        {/* AUTHENTICATED ROUTES */}

        <Route element={<ProtectedRoute />}>

          <Route element={<AppLayout />}>

            {/* COMMON ROUTES */}

            <Route
              path={ROUTES.MARKET}
              element={<MarketPage />}
            />

            <Route
              path={ROUTES.FORBIDDEN}
              element={<ForbiddenPage />}
            />


            {/* TRADER ROUTES */}

            <Route
              element={
                <RoleRoute
                  allowedRoles={[ROLES.TRADER]}
                />
              }
            >

              <Route
                path={ROUTES.DASHBOARD}
                element={<DashboardPage />}
              />

              <Route
                path={ROUTES.TRADING}
                element={<TradingPage />}
              />

              <Route
                path={ROUTES.ORDERS}
                element={<OrdersPage />}
              />

              <Route
                path={ROUTES.PORTFOLIO}
                element={<PortfolioPage />}
              />

              <Route
                path={ROUTES.WALLET}
                element={<WalletPage />}
              />

              <Route
                path={ROUTES.TRADES}
                element={<TradesPage />}
              />

            </Route>


            {/* ADMIN ROUTES */}

            <Route
              element={
                <RoleRoute
                  allowedRoles={[ROLES.ADMIN]}
                />
              }
            >

              <Route
                path={ROUTES.ADMIN}
                element={<AdminDashboardPage />}
              />

              <Route
                path={ROUTES.ADMIN_USERS}
                element={<AdminUsersPage />}
              />

              <Route
                path={ROUTES.ADMIN_STOCKS}
                element={<AdminStocksPage />}
              />

              <Route
                path={ROUTES.ADMIN_ORDERS}
                element={<AdminOrdersPage />}
              />

              <Route
                path={ROUTES.ADMIN_TRADES}
                element={<AdminTradesPage />}
              />

              <Route
                path={ROUTES.ADMIN_WALLETS}
                element={<AdminWalletsPage />}
              />

              <Route
                path={ROUTES.ADMIN_WALLET_DETAILS}
                element={<AdminWalletDetailsPage />}
              />

              <Route
                path={ROUTES.ADMIN_AUDIT_LOGS}
                element={<AdminAuditLogsPage />}
              />

            </Route>

          </Route>

        </Route>


        {/* NOT FOUND ROUTE */}

        <Route
          path="*"
          element={<NotFoundPage />}
        />

      </Routes>

    </Suspense>
  );
}