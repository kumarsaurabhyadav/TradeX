import { ShieldCheck } from 'lucide-react';

import {
  useAdminAuditLogs,
} from '../../features/admin/useAdminData';

import {
  formatAdminDateTime,
} from '../../features/admin/adminUtils';

import AdminRecordsPage from '../../features/admin/components/AdminRecordsPage';

const FILTERS = [
  {
    key: 'adminUserId',
    label: 'Administrator ID',
    numeric: true,
    placeholder: 'Enter admin ID',
  },
  {
    key: 'targetType',
    label: 'Target Type',
    placeholder: 'Enter target type',
  },
  {
    key: 'targetId',
    label: 'Target ID',
    numeric: true,
    placeholder: 'Enter target ID',
  },
];

const COLUMNS = [
  {
    key: 'id',
    label: 'Log ID',
  },
  {
    key: 'adminUserId',
    label: 'Admin ID',
  },
  {
    key: 'action',
    label: 'Action',
    render: (log) => (
      <span className="rounded-lg bg-primary/10 px-2.5 py-1 text-xs font-medium text-primary">
        {log.action?.replaceAll('_', ' ') ?? '—'}
      </span>
    ),
  },
  {
    key: 'targetType',
    label: 'Target Type',
  },
  {
    key: 'targetId',
    label: 'Target ID',
  },
  {
    key: 'previousValue',
    label: 'Previous Value',
    render: (log) => (
      <span className="text-text-secondary">
        {log.previousValue ?? '—'}
      </span>
    ),
  },
  {
    key: 'newValue',
    label: 'New Value',
    render: (log) => (
      <span className="font-medium">
        {log.newValue ?? '—'}
      </span>
    ),
  },
  {
    key: 'reason',
    label: 'Reason',
    render: (log) => (
      <p className="max-w-80 whitespace-normal wrap-break-word text-sm text-text-secondary">
        {log.reason ?? '—'}
      </p>
    ),
  },
  {
    key: 'createdAt',
    label: 'Action Time',
    render: (log) =>
      formatAdminDateTime(log.createdAt),
  },
];

export default function AdminAuditLogsPage() {
  return (
    <AdminRecordsPage
      title="Audit Logs"
      description="Review recorded administrative actions and account status changes."
      icon={ShieldCheck}
      useRecords={useAdminAuditLogs}
      columns={COLUMNS}
      rowKey="id"
      filters={FILTERS}
    >

      <div className="flex items-center gap-3 rounded-xl border border-primary/20 bg-primary/5 p-4">

        <ShieldCheck
          size={22}
          className="shrink-0 text-primary"
        />

        <div>

          <p className="text-sm font-semibold">
            Administrative Accountability
          </p>

          <p className="mt-1 text-xs text-text-secondary">
            Recorded administrative changes can be reviewed here.
            Audit records cannot be edited through this interface.
          </p>

        </div>

      </div>

    </AdminRecordsPage>
  );
}