import { useState } from 'react';

import { Outlet } from 'react-router-dom';

import Sidebar from './Sidebar';
import Header from './Header';
import MarketTicker from './MarketTicker';
import Footer from './Footer';

import { useAppSelector } from '../../hooks/useAppSelector';

import { ROLES } from '../../constants/roles';

export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] =
    useState(false);

  const user = useAppSelector(
    (state) => state.auth.user
  );

  const isTrader = user?.role === ROLES.TRADER;

  return (
    <div className="flex h-dvh overflow-hidden bg-background">

      <Sidebar
        isOpen={sidebarOpen}
        onClose={() => setSidebarOpen(false)}
      />

      <div className="flex min-w-0 flex-1 flex-col">

        <Header
          onMenuClick={() => setSidebarOpen(true)}
        />

        {isTrader && <MarketTicker />}

        <main className="flex-1 overflow-y-auto">

          <div className="mx-auto max-w-400 p-4 md:p-6">

            <Outlet />

          </div>

        </main>

        <Footer />

      </div>

    </div>
  );
}