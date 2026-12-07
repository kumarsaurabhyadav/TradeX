import Skeleton from '../../components/ui/Skeleton';


export default function StockTableSkeleton() {

  return (

    <div className="overflow-x-auto">

      <div className="min-w-[1000px]">

        {Array.from(
          { length: 8 },
          (_, row) => (

            <div
              key={row}
              className="grid grid-cols-8 items-center gap-5 border-b border-border px-5 py-5"
            >

              <div className="flex items-center gap-3">

                <Skeleton className="h-10 w-10 shrink-0 rounded-lg" />

                <div className="space-y-2">

                  <Skeleton className="h-4 w-16" />

                  <Skeleton className="h-3 w-20" />

                </div>

              </div>

              {Array.from(
                { length: 7 },
                (_, column) => (

                  <Skeleton
                    key={column}
                    className="h-4 w-16"
                  />

                )
              )}

            </div>

          )
        )}

      </div>

    </div>

  );
}