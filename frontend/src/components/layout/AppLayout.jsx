import { useState } from 'react';

import { Outlet } from 'react-router-dom';

import Sidebar from './Sidebar';

import Header from './Header';

import MarketTicker from './MarketTicker';

import Footer from './Footer';

export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(false);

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

        <MarketTicker />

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