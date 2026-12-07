import {
  Activity,
  ShieldCheck,
  Zap,
  BarChart3,
  LockKeyhole,
} from 'lucide-react';

import { Link } from 'react-router-dom';

import { ROUTES } from '../../constants/routes';

const features = [
  {
    icon: Zap,
    title: 'Real-Time Trading',
    description:
      'Experience live order matching and market updates.',
  },

  {
    icon: ShieldCheck,
    title: 'Secure Transactions',
    description:
      'JWT authentication and transactional settlement.',
  },

  {
    icon: BarChart3,
    title: 'Portfolio Management',
    description:
      'Monitor holdings, wallet balances and trading performance.',
  },
];

export default function AuthLayout({
  title,
  description,
  children,
}) {
  return (
    <main className="grid min-h-dvh bg-background lg:grid-cols-2">

      {/* LEFT BRANDING PANEL */}

      <section className="relative hidden flex-col justify-between overflow-hidden border-r border-border bg-sidebar p-12 lg:flex">

        <div className="pointer-events-none absolute -right-40 -top-40 h-100 w-100 rounded-full bg-primary/10 blur-[120px]" />

        <Link
          to={ROUTES.HOME}
          className="relative flex items-center gap-3"
        >

          <div className="rounded-xl bg-primary/10 p-3">

            <Activity
              size={28}
              className="text-primary"
            />

          </div>

          <span className="text-3xl font-bold">
            Trade<span className="text-primary">X</span>
          </span>

        </Link>

        <div className="relative max-w-xl">

          <span className="rounded-full border border-primary/20 bg-primary/10 px-4 py-2 text-xs font-medium text-primary">
            NEXT-GENERATION TRADING SIMULATOR
          </span>

          <h1 className="mt-8 text-5xl font-bold leading-tight xl:text-6xl">

            Trade smarter.

            <br />

            <span className="text-primary">
              Build confidence.
            </span>

          </h1>

          <p className="mt-5 max-w-lg leading-relaxed text-text-secondary">
            Explore a real-time stock exchange simulation
            powered by a price-time priority matching engine.
          </p>

          <div className="mt-10 space-y-6">

            {features.map(
              ({ icon: Icon, title, description }) => (

                <div
                  key={title}
                  className="flex items-start gap-4"
                >

                  <div className="rounded-lg border border-border bg-surface p-3">

                    <Icon
                      size={22}
                      className="text-primary"
                    />

                  </div>

                  <div>

                    <h3 className="font-semibold">
                      {title}
                    </h3>

                    <p className="mt-1 text-sm text-text-secondary">
                      {description}
                    </p>

                  </div>

                </div>

              )
            )}

          </div>

        </div>

        <div className="flex items-center gap-2 text-xs text-text-muted">

          <LockKeyhole size={14} />

          Simulation platform. No real-money transactions.

        </div>

      </section>

      {/* RIGHT AUTHENTICATION PANEL */}

      <section className="flex items-center justify-center px-6 py-12">

        <div className="w-full max-w-md">

          <div className="mb-10 flex items-center gap-2 lg:hidden">

            <Activity
              size={28}
              className="text-primary"
            />

            <span className="text-3xl font-bold">
              Trade<span className="text-primary">X</span>
            </span>

          </div>

          <h2 className="text-3xl font-bold tracking-tight">
            {title}
          </h2>

          <p className="mt-3 text-sm leading-relaxed text-text-secondary">
            {description}
          </p>

          <div className="mt-8">
            {children}
          </div>

          <p className="mt-10 text-center text-xs text-text-muted">
            TradeX · Stock Exchange Simulation
          </p>

        </div>

      </section>

    </main>
  );
}