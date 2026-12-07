import { Construction } from 'lucide-react';

import { Link } from 'react-router-dom';

import Card from '../../components/ui/Card';

import EmptyState from '../../components/common/EmptyState';

import PageHeader from '../../components/common/PageHeader';

import { ROUTES } from '../../constants/routes';

import { ROLES } from '../../constants/roles';

import { useAppSelector } from '../../hooks/useAppSelector';

export default function ComingSoonPage({ title }) {
  const user = useAppSelector(
    (state) => state.auth.user
  );

  const homeRoute =
    user?.role === ROLES.ADMIN
      ? ROUTES.ADMIN
      : ROUTES.DASHBOARD;

  return (
    <div className="space-y-6">

      <PageHeader
        title={title}
        description="This module is currently under development."
      />

      <Card>

        <EmptyState
          icon={Construction}
          title={`${title} — Coming Soon`}
          description="This module will be connected to the TradeX backend in an upcoming development phase."
          action={
            <Link
              to={homeRoute}
              className="inline-block rounded-lg bg-primary px-5 py-2.5 text-sm font-semibold text-background"
            >
              Back to Dashboard
            </Link>
          }
        />

      </Card>

    </div>
  );
}