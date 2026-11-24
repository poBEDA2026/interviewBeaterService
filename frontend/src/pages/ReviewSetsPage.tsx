import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { listReviewSets, ReviewSet } from '@/api/review';
import { LogoutButton } from '@/components/LogoutButton';
import { useAuth } from '@/auth/useAuth';

export function ReviewSetsPage() {
  const { user } = useAuth();
  const [sets, setSets] = useState<ReviewSet[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    listReviewSets()
      .then(setSets)
      .catch(() => setError('Failed to load review sets.'));
  }, []);

  return (
    <div className="mx-auto max-w-2xl px-4 py-10">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-gray-900">Review sets</h1>
          {user && <p className="text-sm text-gray-500">Signed in as {user.email}</p>}
        </div>
        <LogoutButton />
      </div>

      <p className="mb-4">
        <Link to="/" className="text-sm text-blue-600 hover:underline">← All questions</Link>
      </p>

      {error && <p className="text-sm text-red-600" role="alert">{error}</p>}

      {sets === null && !error && (
        <p className="text-sm text-gray-500">Loading…</p>
      )}

      {sets && sets.length === 0 && (
        <p className="text-sm text-gray-500">No review sets yet.</p>
      )}

      {sets && sets.length > 0 && (
        <ul className="divide-y divide-gray-200 rounded-md border border-gray-200 bg-white">
          {sets.map((s) => (
            <li key={s.id} className="flex items-center justify-between p-4">
              <div>
                <p className="text-gray-900">{s.title}</p>
                {s.description && <p className="text-sm text-gray-500">{s.description}</p>}
                <p className="text-sm text-gray-500">{s.questionCount} questions</p>
              </div>
              <Link
                to={`/review-sets/${s.id}/attempt`}
                className="rounded-md border border-gray-300 px-3 py-1.5 text-sm text-gray-900 hover:bg-gray-50"
              >
                Start
              </Link>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
