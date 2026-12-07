import { AlertCircle, RefreshCw } from 'lucide-react';

import Button from '../ui/Button';

export default function ErrorState({
  title = 'Something went wrong',
  message = 'Unable to load the requested data.',
  onRetry,
}) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-12 text-center">

      <AlertCircle
        size={36}
        className="text-loss"
      />

      <h3 className="mt-4 font-semibold">
        {title}
      </h3>

      <p className="mt-2 text-sm text-text-secondary">
        {message}
      </p>

      {onRetry && (
        <Button
          variant="outline"
          className="mt-5"
          onClick={onRetry}
        >
          <RefreshCw size={15} />

          Try Again
        </Button>
      )}

    </div>
  );
}