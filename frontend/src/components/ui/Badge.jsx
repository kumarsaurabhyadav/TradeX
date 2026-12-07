import { cn } from '../../utils/cn';

const variants = {
  success: 'bg-profit/10 text-profit',

  danger: 'bg-loss/10 text-loss',

  warning: 'bg-warning/10 text-warning',

  neutral: 'bg-border text-text-secondary',

  primary: 'bg-primary/10 text-primary',
};

export default function Badge({
  children,
  variant = 'neutral',
  className,
}) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5',
        'rounded-md px-2 py-1 text-xs font-medium',
        variants[variant],
        className
      )}
    >
      {children}
    </span>
  );
}