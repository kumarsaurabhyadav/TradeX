import { cn } from '../../../utils/cn';

const ICON_STYLES = {
  green: 'bg-emerald-500/10 text-emerald-400',
  blue: 'bg-blue-500/10 text-blue-400',
  purple: 'bg-violet-500/10 text-violet-400',
  amber: 'bg-amber-500/10 text-amber-400',
  red: 'bg-red-500/10 text-red-400',
};

export default function AdminStatCard({
  title,
  value,
  description,
  icon: Icon,
  color = 'green',
  isLoading = false,
  isError = false,
}) {
  return (
    <section className="rounded-xl border border-border bg-surface p-5">

      <div className="flex items-start justify-between gap-3">

        <p className="text-sm font-medium text-text-secondary">
          {title}
        </p>

        {Icon && (
          <div
            className={cn(
              'rounded-lg p-2.5',
              ICON_STYLES[color] ??
                ICON_STYLES.green
            )}
          >
            <Icon size={20} />
          </div>
        )}

      </div>

      {isLoading ? (
        <div className="mt-4 h-8 w-28 animate-pulse rounded bg-surface-hover" />
      ) : (
        <h3 className="mt-3 break-words text-2xl font-bold tracking-tight">
          {isError ? 'Unavailable' : value}
        </h3>
      )}

      <p className="mt-2 text-xs text-text-muted">
        {isError
          ? 'Unable to retrieve statistics'
          : description}
      </p>

    </section>
  );
}