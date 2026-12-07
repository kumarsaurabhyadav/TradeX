import { useId } from 'react';

import { cn } from '../../utils/cn';

export default function Input({
  label,
  error,
  className,
  id,
  ref,
  ...props
}) {
  const generatedId = useId();

  const inputId = id || generatedId;

  return (
    <div className="space-y-2">

      {label && (
        <label
          htmlFor={inputId}
          className="block text-sm font-medium text-text-primary"
        >
          {label}
        </label>
      )}

      <input
        {...props}
        id={inputId}
        ref={ref}
        aria-invalid={Boolean(error)}
        aria-describedby={
          error ? `${inputId}-error` : undefined
        }
        className={cn(
          'h-12 w-full rounded-lg border bg-background px-4',
          'text-sm text-text-primary outline-none',
          'placeholder:text-text-muted',
          'focus:border-primary',
          'disabled:opacity-50',

          error
            ? 'border-loss'
            : 'border-border',

          className
        )}
      />

      {error && (
        <p
          id={`${inputId}-error`}
          role="alert"
          className="text-xs text-loss"
        >
          {error}
        </p>
      )}

    </div>
  );
}