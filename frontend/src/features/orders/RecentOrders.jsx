import { ClipboardList } from 'lucide-react';

import { Link } from 'react-router-dom';

import Card from '../../components/ui/Card';

import EmptyState from '../../components/common/EmptyState';

import { ROUTES } from '../../constants/routes';

export default function RecentOrders() {
  return (
    <Card>

      <div className="flex items-center justify-between border-b border-border p-5">

        <h2 className="font-semibold">
          Recent Orders
        </h2>

        <Link
          to={ROUTES.ORDERS}
          className="text-xs font-medium text-primary hover:underline"
        >
          View All
        </Link>

      </div>

      <EmptyState
        icon={ClipboardList}
        title="Order history not loaded"
        description="Your latest buy and sell orders will appear here after account integration."
      />

    </Card>
  );
}