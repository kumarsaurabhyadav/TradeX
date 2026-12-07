import { Link } from 'react-router-dom';

import { ROUTES } from '../../constants/routes';

export default function NotFoundPage() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-[#0B0E11] text-white">

      <div className="text-center">

        <h1 className="text-8xl font-bold text-emerald-400">
          404
        </h1>

        <h2 className="mt-4 text-2xl font-semibold">
          Page Not Found
        </h2>

        <p className="mt-3 text-gray-400">
          The page you are looking for does not exist.
        </p>

        <Link
          to={ROUTES.DASHBOARD}
          className="mt-6 inline-block rounded-lg bg-emerald-500 px-6 py-3 font-semibold text-black"
        >
          Back to Dashboard
        </Link>

      </div>

    </main>
  );
}