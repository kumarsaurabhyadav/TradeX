import { NavLink, Link } from 'react-router-dom';

import {
  Activity,
  X,
  ChevronRight,
} from 'lucide-react';

import {
  navigationItems,
  adminNavigationItems,
} from '../../constants/navigation';

import { ROUTES } from '../../constants/routes';

import { ROLES } from '../../constants/roles';

import { useAppSelector } from '../../hooks/useAppSelector';

import { cn } from '../../utils/cn';

export default function Sidebar({
  isOpen,
  onClose,
}) {
  const user = useAppSelector(
    (state) => state.auth.user
  );

  const isAdmin = user?.role === ROLES.ADMIN;

const items = isAdmin
  ? adminNavigationItems
  : navigationItems;

const homeRoute = isAdmin
  ? ROUTES.ADMIN
  : ROUTES.DASHBOARD;

  return (
    <>

      {isOpen && (
        <button
          aria-label="Close navigation"
          onClick={onClose}
          className="fixed inset-0 z-40 bg-black/60 lg:hidden"
        />
      )}

      <aside
        className={cn(
          'fixed inset-y-0 left-0 z-50',
          'flex w-60 flex-col',
          'border-r border-border bg-sidebar',
          'transition-transform duration-200',
          'lg:static lg:z-auto lg:translate-x-0',
          isOpen
            ? 'translate-x-0'
            : '-translate-x-full'
        )}
      >

        <div className="flex h-17 items-center justify-between border-b border-border px-5">

          <Link
            to={homeRoute}
            onClick={onClose}
            className="flex items-center gap-2"
          >

            <div className="rounded-lg bg-primary/10 p-2">

              <Activity
                size={23}
                className="text-primary"
              />

            </div>

            <span className="text-2xl font-bold tracking-tight">
              Trade<span className="text-primary">X</span>
            </span>

          </Link>

          <button
            onClick={onClose}
            aria-label="Close sidebar"
            className="text-text-secondary lg:hidden"
          >
            <X size={22} />
          </button>

        </div>

        <div className="flex-1 overflow-y-auto px-3 py-6">

          <p className="mb-3 px-3 text-[10px] font-semibold tracking-widest text-text-muted">
            WORKSPACE
          </p>

          <nav className="space-y-1">

            {items.map(({ label, path, icon: Icon }) => (

              <NavLink
                key={path}
                to={path}
                onClick={onClose}
                className={({ isActive }) =>
                  cn(
                    'group flex items-center gap-3',
                    'rounded-lg px-3 py-3 text-sm font-medium',

                    isActive
                      ? 'bg-primary/10 text-primary'
                      : 'text-text-secondary hover:bg-surface-hover hover:text-text-primary'
                  )
                }
              >

                <Icon size={19} />

                <span className="flex-1">
                  {label}
                </span>

                <ChevronRight
                  size={14}
                  className="opacity-0 group-hover:opacity-100"
                />

              </NavLink>

            ))}

          </nav>

        </div>

        <div className="border-t border-border p-4">

          <div className="rounded-lg border border-border bg-surface p-3">

            <div className="flex items-center gap-2">

              <span className="h-2 w-2 rounded-full bg-primary" />

              <span className="text-xs font-medium">
                Simulation Environment
              </span>

            </div>

            <p className="mt-2 text-[11px] leading-relaxed text-text-muted">
              TradeX stock exchange simulator.
              No real-money transactions.
            </p>

          </div>

        </div>

      </aside>

    </>
  );
}