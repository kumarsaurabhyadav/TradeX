import {
  ChevronLeft,
  ChevronRight,
} from 'lucide-react';

import Button from '../../components/ui/Button';


export default function MarketPagination({
  page = 0,
  size = 20,
  totalElements = 0,
  totalPages = 0,
  hasNext = false,
  hasPrevious = false,
  isFetching = false,
  onPageChange,
}) {

  const firstItem = totalElements === 0
    ? 0
    : Math.min(
        page * size + 1,
        totalElements
      );

  const lastItem = Math.min(
    (page + 1) * size,
    totalElements
  );


  return (

    <div className="flex flex-wrap items-center justify-between gap-4 border-t border-border p-4">

      <p className="text-xs text-text-secondary">

        Showing {firstItem}–{lastItem} of{' '}

        {totalElements.toLocaleString('en-IN')}

        {' '}instruments

      </p>

      <div className="flex items-center gap-3">

        <Button
          variant="outline"
          size="sm"
          disabled={!hasPrevious || isFetching}
          onClick={() => onPageChange(page - 1)}
        >

          <ChevronLeft size={15} />

          Previous

        </Button>

        <span className="text-xs text-text-secondary">

          Page {totalPages === 0 ? 0 : page + 1}

          {' '}of {totalPages}

        </span>

        <Button
          variant="outline"
          size="sm"
          disabled={!hasNext || isFetching}
          onClick={() => onPageChange(page + 1)}
        >

          Next

          <ChevronRight size={15} />

        </Button>

      </div>

    </div>

  );
}