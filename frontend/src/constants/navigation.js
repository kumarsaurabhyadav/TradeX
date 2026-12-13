import {
  LayoutDashboard,
  ChartNoAxesCombined,
  CandlestickChart,
  ClipboardList,
  BriefcaseBusiness,
  Wallet,
  ArrowLeftRight,
  ChartCandlestick,
  Users,
  ScrollText,
} from 'lucide-react';

import { ROUTES } from './routes';

export const navigationItems = [
  {
    label: 'Dashboard',
    path: ROUTES.DASHBOARD,
    icon: LayoutDashboard,
  },

  {
    label: 'Markets',
    path: ROUTES.MARKET,
    icon: ChartNoAxesCombined,
  },

  {
    label: 'Trading',
    path: '/trading/TCS',
    icon: CandlestickChart,
  },

  {
    label: 'Orders',
    path: ROUTES.ORDERS,
    icon: ClipboardList,
  },

  {
    label: 'Portfolio',
    path: ROUTES.PORTFOLIO,
    icon: BriefcaseBusiness,
  },

  {
    label: 'Wallet',
    path: ROUTES.WALLET,
    icon: Wallet,
  },

  {
    label: 'Trade History',
    path: ROUTES.TRADES,
    icon: ArrowLeftRight,
  },
];

export const adminNavigationItems = [
  {
    label: 'Overview',
    path: ROUTES.ADMIN,
    icon: LayoutDashboard,
  },

  {
    label: 'User Management',
    path: ROUTES.ADMIN_USERS,
    icon: Users,
  },

  {
    label: 'Stock Management',
    path: ROUTES.ADMIN_STOCKS,
    icon: ChartCandlestick,
  },

  {
    label: 'Order Management',
    path: ROUTES.ADMIN_ORDERS,
    icon: ClipboardList,
  },

  {
    label: 'Trade Management',
    path: ROUTES.ADMIN_TRADES,
    icon: ArrowLeftRight,
  },

  {
    label: 'Wallet Management',
    path: ROUTES.ADMIN_WALLETS,
    icon: Wallet,
  },

  {
    label: 'Audit Logs',
    path: ROUTES.ADMIN_AUDIT_LOGS,
    icon: ScrollText,
  },

  {
    label: 'Markets',
    path: ROUTES.MARKET,
    icon: ChartNoAxesCombined,
  },
];