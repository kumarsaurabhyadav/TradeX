import { useState, useEffect } from 'react';

import {
  Users,
  Search,
  RefreshCw,
  Settings2,
} from 'lucide-react';

import { useAdminUsers } from '../../features/admin/useAdminData';

import { formatAdminDateTime } from '../../features/admin/adminUtils';

import AdminDataTable from '../../features/admin/components/AdminDataTable';

import AdminStatusBadge from '../../features/admin/components/AdminStatusBadge';

import AdminUserStatusDialog from '../../features/admin/components/AdminUserStatusDialog';

export default function AdminUsersPage() {
  const [search, setSearch] = useState('');

  const [debouncedSearch, setDebouncedSearch] =
    useState('');

  const [role, setRole] = useState('');

  const [status, setStatus] = useState('');

  const [page, setPage] = useState(0);

  const [selectedUser, setSelectedUser] =
    useState(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(search.trim());
    }, 350);

    return () => clearTimeout(timer);
  }, [search]);

  const query = useAdminUsers({
    page,
    size: 20,
    search: debouncedSearch || undefined,
    role: role || undefined,
    status: status || undefined,
  });

  const columns = [
    {
      key: 'userId',
      label: 'ID',
    },
    {
      key: 'fullName',
      label: 'User',
      render: (user) => (
        <div>
          <p className="font-medium">
            {user.fullName}
          </p>

          <p className="mt-1 text-xs text-text-muted">
            {user.email}
          </p>
        </div>
      ),
    },
    {
      key: 'role',
      label: 'Role',
      render: (user) => (
        <AdminStatusBadge status={user.role} />
      ),
    },
    {
      key: 'status',
      label: 'Status',
      render: (user) => (
        <AdminStatusBadge status={user.status} />
      ),
    },
    {
      key: 'createdAt',
      label: 'Registered',
      render: (user) =>
        formatAdminDateTime(user.createdAt),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (user) => (
        user.role === 'TRADER' ? (

          <button
            type="button"
            onClick={() => setSelectedUser(user)}
            className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-xs hover:bg-background"
          >
            <Settings2 size={14} />
            Manage
          </button>

        ) : (

          <span className="text-xs text-text-muted">
            Protected
          </span>

        )
      ),
    },
  ];

  return (
    <div className="space-y-6">

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div>

          <h1 className="flex items-center gap-2 text-2xl font-bold">

            <Users className="text-primary" />

            User Management

          </h1>

          <p className="mt-2 text-sm text-text-secondary">
            Monitor and manage registered platform accounts.
          </p>

        </div>

        <button
          type="button"
          disabled={query.isFetching}
          onClick={() => query.refetch()}
          className="flex items-center gap-2 rounded-lg border border-border px-4 py-2 text-sm"
        >

          <RefreshCw
            size={16}
            className={
              query.isFetching ? 'animate-spin' : ''
            }
          />

          Refresh

        </button>

      </div>

      <div className="flex flex-wrap gap-3 rounded-xl border border-border bg-surface p-4">

        <div className="flex min-w-48 flex-1 items-center gap-2 rounded-lg border border-border bg-background px-3">

          <Search size={17} className="text-text-muted" />

          <input
            aria-label="Search users"
            value={search}
            maxLength={100}
            placeholder="Search name or email..."
            onChange={(event) => {
              setSearch(event.target.value);
              setPage(0);
            }}
            className="w-full bg-transparent py-3 text-sm outline-none"
          />

        </div>

        <select
          aria-label="Filter user role"
          value={role}
          onChange={(event) => {
            setRole(event.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-border bg-background px-3 py-2 text-sm"
        >
          <option value="">All Roles</option>
          <option value="ADMIN">Admin</option>
          <option value="TRADER">Trader</option>
        </select>

        <select
          aria-label="Filter user status"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-border bg-background px-3 py-2 text-sm"
        >
          <option value="">All Statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="SUSPENDED">Suspended</option>
          <option value="INACTIVE">Inactive</option>
        </select>

      </div>

      <AdminDataTable
        columns={columns}
        rows={query.data?.content ?? []}
        rowKey="userId"
        page={page}
        totalPages={query.data?.totalPages ?? 0}
        totalElements={query.data?.totalElements ?? 0}
        onPageChange={setPage}
        isLoading={query.isLoading}
        isFetching={query.isFetching}
        isError={query.isError}
        onRetry={() => query.refetch()}
        emptyMessage="No matching users found"
      />

      {selectedUser && (
        <AdminUserStatusDialog
          key={selectedUser.userId}
          user={selectedUser}
          onClose={() => setSelectedUser(null)}
        />
      )}

    </div>
  );
}