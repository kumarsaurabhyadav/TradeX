import { useState, useId } from 'react';

import {
  Eye,
  EyeOff,
} from 'lucide-react';

import { cn } from '../../utils/cn';

export default function PasswordInput({
  label = 'Password',
  error,
  id,
  ref,
  ...props
}) {
  const [visible, setVisible] = useState(false);

  const generatedId = useId();

  const inputId = id || generatedId;

  return (
    <div className="space-y-2">

      <label
        htmlFor={inputId}
        className="block text-sm font-medium"
      >
        {label}
      </label>

      <div className="relative">

        <input
          {...props}
          id={inputId}
          ref={ref}
          type={visible ? 'text' : 'password'}
          aria-invalid={Boolean(error)}
          aria-describedby={
            error ? `${inputId}-error` : undefined
          }
          className={cn(
            'h-12 w-full rounded-lg border bg-background',
            'pl-4 pr-12 text-sm outline-none',
            'placeholder:text-text-muted focus:border-primary',

            error
              ? 'border-loss'
              : 'border-border'
          )}
        />

        <button
          type="button"
          onClick={() => setVisible(!visible)}
          aria-label={
            visible
              ? 'Hide password'
              : 'Show password'
          }
          className="absolute inset-y-0 right-0 flex items-center px-4 text-text-secondary hover:text-text-primary"
        >

          {visible
            ? <EyeOff size={18} />
            : <Eye size={18} />
          }

        </button>

      </div>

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