import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import {
  AttemptQuestion,
  AttemptState,
  getAttemptState,
  saveAnswer,
  startAttempt,
  submitAttempt,
} from '@/api/review';
import { cn } from '@/lib/utils';

export function ReviewAttemptPage() {
  const { setId } = useParams();
  const navigate = useNavigate();
  const [state, setState] = useState<AttemptState | null>(null);
  const [currentIndex, setCurrentIndex] = useState(0);
  const [selected, setSelected] = useState<Record<number, number>>({});
  const [error, setError] = useState<string | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    setLoadError(null);
    startAttempt(Number(setId))
      .then((started) => getAttemptState(started.attemptId))
      .then((loaded) => {
        if (loaded.status === 'SUBMITTED') {
          navigate(`/attempts/${loaded.attemptId}/result`, { replace: true });
          return;
        }
        setState(loaded);
      })
      .catch(() => setLoadError('Failed to load review.'));
  }, [setId, navigate]);

  if (loadError) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-10">
        <div className="mb-6">
          <Link to="/review-sets" className="text-sm text-blue-600 hover:underline">← Review sets</Link>
        </div>
        <p className="text-sm text-red-600" role="alert">{loadError}</p>
      </div>
    );
  }

  if (!state) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-10">
        <p className="text-sm text-gray-500">Loading…</p>
      </div>
    );
  }

  const questions = state.questions;
  const question: AttemptQuestion | undefined = questions[currentIndex];
  const effectiveSelected = (q: AttemptQuestion): number | null =>
    selected[q.questionId] ?? q.selectedAnswerId;
  const answeredCount = questions.filter((q) => effectiveSelected(q) !== null).length;
  const unanswered = state.totalQuestions - answeredCount;
  const isLast = currentIndex >= questions.length - 1;

  function chooseAnswer(q: AttemptQuestion, answerId: number) {
    const previous = selected[q.questionId] ?? q.selectedAnswerId;
    setSelected((map) => ({ ...map, [q.questionId]: answerId }));
    setError(null);
    saveAnswer(state!.attemptId, q.questionId, answerId).catch((e: unknown) => {
      if (axios.isAxiosError(e) && e.response?.status === 409) {
        navigate(`/attempts/${state!.attemptId}/result`, { replace: true });
        return;
      }
      setSelected((map) => {
        const next = { ...map };
        if (previous === null) delete next[q.questionId];
        else next[q.questionId] = previous;
        return next;
      });
      setError('Failed to save answer.');
    });
  }

  async function handleSubmit() {
    setSubmitting(true);
    setError(null);
    try {
      await submitAttempt(state!.attemptId);
      navigate(`/attempts/${state!.attemptId}/result`);
    } catch {
      setError('Failed to submit.');
      setSubmitting(false);
    }
  }

  function optionClasses(q: AttemptQuestion, optionId: number): string {
    const base = 'w-full rounded-md border p-4 text-left transition-colors';
    return cn(
      base,
      optionId === effectiveSelected(q)
        ? 'border-blue-600 bg-blue-50'
        : 'border-gray-200 bg-white hover:bg-gray-50',
    );
  }

  return (
    <div className="mx-auto max-w-2xl px-4 py-10">
      <div className="mb-6">
        <Link to="/review-sets" className="text-sm text-blue-600 hover:underline">← Review sets</Link>
      </div>

      {error && <p className="mb-4 text-sm text-red-600" role="alert">{error}</p>}

      <p className="mb-2 text-sm text-gray-500">
        Question {currentIndex + 1} of {state.totalQuestions}
      </p>
      <p className="mb-2 text-sm text-gray-500">
        {state.totalQuestions - answeredCount} unanswered
      </p>

      {question && (
        <>
          <h1 className="mb-6 text-2xl font-semibold text-gray-900">{question.title}</h1>

          {question.answers.length === 0 && (
            <p className="text-sm text-gray-500">No answer options for this question.</p>
          )}

          {question.answers.length > 0 && (
            <div className="space-y-2">
              {question.answers.map((option) => (
                <button
                  key={option.id}
                  type="button"
                  className={optionClasses(question, option.id)}
                  onClick={() => chooseAnswer(question, option.id)}
                >
                  {option.text}
                </button>
              ))}
            </div>
          )}

          {isLast && unanswered > 0 && (
            <p className="mt-6 text-sm text-gray-500">
              {unanswered} unanswered will be marked incorrect
            </p>
          )}

          <div className="mt-6 flex gap-2">
            <button
              type="button"
              className="rounded-md border border-gray-300 px-3 py-1.5 text-sm text-gray-900 hover:bg-gray-50 disabled:opacity-50"
              onClick={() => setCurrentIndex((i) => Math.max(0, i - 1))}
              disabled={currentIndex === 0}
            >
              Prev
            </button>
            {isLast ? (
              <button
                type="button"
                className="rounded-md border border-gray-300 px-3 py-1.5 text-sm text-gray-900 hover:bg-gray-50 disabled:opacity-50"
                onClick={handleSubmit}
                disabled={submitting}
              >
                Submit
              </button>
            ) : (
              <button
                type="button"
                className="rounded-md border border-gray-300 px-3 py-1.5 text-sm text-gray-900 hover:bg-gray-50 disabled:opacity-50"
                onClick={() => setCurrentIndex((i) => Math.min(questions.length - 1, i + 1))}
              >
                Next
              </button>
            )}
          </div>
        </>
      )}
    </div>
  );
}
