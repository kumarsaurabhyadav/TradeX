import {
  LayoutDashboard,
  ChartNoAxesCombined,
  CandlestickChart,
  ClipboardList,
  BriefcaseBusiness,
  Wallet,
  ArrowLeftRight,
  ShieldCheck,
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
    label: 'Administration',
    path: ROUTES.ADMIN,
    icon: ShieldCheck,
  },

  {
    label: 'Markets',
    path: ROUTES.MARKET,
    icon: ChartNoAxesCombined,
  },
];