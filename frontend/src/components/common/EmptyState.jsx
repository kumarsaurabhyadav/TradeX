import { Inbox } from 'lucide-react';

export default function EmptyState({
  title = 'No data available',
  description = 'There is nothing to display yet.',
  icon: Icon = Inbox,
  action,
}) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-12 text-center">

      <div className="rounded-full bg-surface-hover p-4">

        <Icon
          size={28}
          className="text-text-secondary"
        />

      </div>

      <h3 className="mt-4 text-sm font-semibold">
        {title}
      </h3>

      <p className="mt-2 max-w-xs text-sm text-text-secondary">
        {description}
      </p>

      {action && (
        <div className="mt-5">
          {action}
        </div>
      )}

    </div>
  );
}