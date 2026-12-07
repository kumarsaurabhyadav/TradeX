export default function PageHeader({
  title,
  description,
  children,
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-4">

      <div>

        <h1 className="text-2xl font-bold tracking-tight md:text-3xl">
          {title}
        </h1>

        {description && (
          <p className="mt-1.5 text-sm text-text-secondary">
            {description}
          </p>
        )}

      </div>

      {children && (
        <div className="flex items-center gap-3">
          {children}
        </div>
      )}

    </div>
  );
}