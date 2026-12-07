import { cn } from '../../utils/cn';

export default function Card({
  children,
  className,
  ...props
}) {
  return (
    <section
      {...props}
      className={cn(
        'rounded-xl border border-border bg-surface',
        className
      )}
    >
      {children}
    </section>
  );
}