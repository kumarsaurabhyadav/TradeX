import { useState } from 'react';

import {
  Search,
  Bell,
  Menu,
  UserRound,
  LogOut,
} from 'lucide-react';

import { useNavigate } from 'react-router-dom';

import { ROUTES } from '../../constants/routes';

import { ROLES } from '../../constants/roles';

import { useAuth } from '../../features/auth/useAuth';

import Button from '../ui/Button';

import Badge from '../ui/Badge';

export default function Header({ onMenuClick }) {
  const [search, setSearch] = useState('');

  const navigate = useNavigate();

  const {
    user,
    logout,
  } = useAuth();

  function handleSearch(event) {
    event.preventDefault();

    const symbol = search
      .trim()
      .toUpperCase();

    if (!/^[A-Z0-9._&-]{1,20}$/.test(symbol)) {
      return;
    }

    navigate(
      `/trading/${encodeURIComponent(symbol)}`
    );

    setSearch('');
  }

  function handleLogout() {
    logout();

    navigate(
      ROUTES.LOGIN,
      {
        replace: true,
      }
    );
  }

  return (
    <header className="flex h-17 shrink-0 items-center justify-between gap-4 border-b border-border bg-sidebar px-4 md:px-6">

      <div className="flex min-w-0 flex-1 items-center gap-4">

        <Button
          variant="ghost"
          size="icon"
          onClick={onMenuClick}
          aria-label="Open navigation"
          className="lg:hidden"
        >
          <Menu size={22} />
        </Button>

        {user?.role === ROLES.TRADER && (

          <form
            onSubmit={handleSearch}
            className="flex w-full max-w-sm items-center gap-3 rounded-lg border border-border bg-background px-3"
          >

            <Search
              size={18}
              className="shrink-0 text-text-secondary"
            />

            <input
              type="search"
              value={search}
              onChange={(event) =>
                setSearch(event.target.value)
              }
              placeholder="Search stock symbol..."
              aria-label="Search stock symbol"
              maxLength={20}
              className="h-10 w-full min-w-0 bg-transparent text-sm outline-none placeholder:text-text-muted"
            />

          </form>

        )}

        {user?.role === ROLES.ADMIN && (
          <span className="text-sm font-semibold">
            Administration Console
          </span>
        )}

      </div>

      <div className="flex shrink-0 items-center gap-3">

        <Button
          variant="ghost"
          size="icon"
          disabled
          title="Notifications coming soon"
          aria-label="Notifications unavailable"
          className="hidden sm:inline-flex"
        >
          <Bell size={20} />
        </Button>

        <div className="hidden h-8 w-px bg-border sm:block" />

        <div className="flex items-center gap-3">

          <div className="rounded-full bg-primary/10 p-2.5">

            <UserRound
              size={19}
              className="text-primary"
            />

          </div>

          <div className="hidden md:block">

            <p className="text-sm font-medium">
              {user?.fullName}
            </p>

            <Badge
              variant={
                user?.role === ROLES.ADMIN
                  ? 'warning'
                  : 'primary'
              }
              className="mt-1"
            >
              {user?.role}
            </Badge>

          </div>

        </div>

        <Button
          variant="ghost"
          size="icon"
          onClick={handleLogout}
          title="Logout"
          aria-label="Logout"
          className="hover:text-loss"
        >
          <LogOut size={20} />
        </Button>

      </div>

    </header>
  );
}