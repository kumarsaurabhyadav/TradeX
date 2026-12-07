import { cn } from '../../utils/cn';

const variants = {
  primary:
    'bg-primary text-background hover:bg-primary/85',

  secondary:
    'bg-surface-hover text-text-primary hover:bg-border',

  outline:
    'border border-border text-text-primary hover:bg-surface-hover',

  ghost:
    'text-text-secondary hover:bg-surface-hover hover:text-text-primary',

  danger:
    'bg-loss text-white hover:bg-loss/85',
};

const sizes = {
  sm: 'h-8 px-3 text-xs',

  md: 'h-10 px-4 text-sm',

  lg: 'h-12 px-6 text-base',

  icon: 'h-10 w-10',
};

export default function Button({
  children,
  variant = 'primary',
  size = 'md',
  className,
  disabled = false,
  type = 'button',
  ...props
}) {
  return (
    <button
      {...props}
      type={type}
      disabled={disabled}
      className={cn(
        'inline-flex items-center justify-center gap-2',
        'rounded-lg font-medium',
        'disabled:opacity-50',
        variants[variant],
        sizes[size],
        className
      )}
    >
      {children}
    </button>
  );
}