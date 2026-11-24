import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AxiosError } from 'axios';
import { ReviewAttemptPage } from '@/pages/ReviewAttemptPage';
import { AttemptState, AttemptResult } from '@/api/review';

vi.mock('@/api/review', () => ({
  startAttempt: vi.fn(),
  getAttemptState: vi.fn(),
  saveAnswer: vi.fn(),
  submitAttempt: vi.fn(),
}));
import { startAttempt, getAttemptState, saveAnswer, submitAttempt } from '@/api/review';
const mockedStartAttempt = vi.mocked(startAttempt);
const mockedGetAttemptState = vi.mocked(getAttemptState);
const mockedSaveAnswer = vi.mocked(saveAnswer);
const mockedSubmitAttempt = vi.mocked(submitAttempt);

const START = {
  attemptId: 42,
  setId: 1,
  setTitle: 'Core Java',
  status: 'IN_PROGRESS' as const,
  startedAt: '2026-11-24T10:00:00Z',
  totalQuestions: 2,
};

const RESULT: AttemptResult = {
  attemptId: 42,
  setId: 1,
  setTitle: 'Core Java',
  totalQuestions: 2,
  correctCount: 2,
  percentage: 100,
  submittedAt: '2026-11-24T10:05:00Z',
  previousAttempt: null,
  improvement: null,
};

function stateWithQ1(overrides: Partial<AttemptState['questions'][number]> = {}): AttemptState {
  return {
    attemptId: 42,
    setId: 1,
    status: 'IN_PROGRESS',
    totalQuestions: 2,
    startedAt: '2026-11-24T10:00:00Z',
    questions: [
      {
        questionId: 101,
        position: 1,
        title: 'What is DI?',
        answers: [
          { id: 10, text: 'Dependency Injection' },
          { id: 11, text: 'Direct Injection' },
        ],
        selectedAnswerId: null,
        isCorrect: null,
        correctAnswerId: null,
        ...overrides,
      },
      {
        questionId: 102,
        position: 2,
        title: 'What is GC?',
        answers: [{ id: 20, text: 'Garbage Collection' }],
        selectedAnswerId: 20,
        isCorrect: null,
        correctAnswerId: null,
      },
    ],
  };
}

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/review-sets/1/attempt']}>
      <Routes>
        <Route path="/review-sets/:setId/attempt" element={<ReviewAttemptPage />} />
        <Route path="/review-sets" element={<div>SETS</div>} />
        <Route path="/attempts/:attemptId/result" element={<div>RESULT</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('ReviewAttemptPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockedStartAttempt.mockResolvedValueOnce(START);
  });

  it('renders first question with options and progress', async () => {
    mockedGetAttemptState.mockResolvedValueOnce(stateWithQ1());
    renderPage();
    expect(await screen.findByText('What is DI?')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Dependency Injection' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Direct Injection' })).toBeInTheDocument();
    expect(screen.getByText('Question 1 of 2')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Prev' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Next' })).toBeEnabled();
  });

  it('saves answer optimistically on option click', async () => {
    mockedGetAttemptState.mockResolvedValueOnce(stateWithQ1());
    mockedSaveAnswer.mockResolvedValueOnce({ answerId: 10, questionId: 101 });
    const user = userEvent.setup();
    renderPage();
    const option = await screen.findByRole('button', { name: 'Dependency Injection' });
    await user.click(option);
    await waitFor(() => expect(saveAnswer).toHaveBeenCalledWith(42, 101, 10));
    expect(option).toHaveClass('border-blue-600');
  });

  it('rolls back selection and shows error when saving fails', async () => {
    mockedGetAttemptState.mockResolvedValueOnce(stateWithQ1());
    mockedSaveAnswer.mockRejectedValueOnce(new Error('boom'));
    const user = userEvent.setup();
    renderPage();
    const option = await screen.findByRole('button', { name: 'Dependency Injection' });
    await user.click(option);
    expect(await screen.findByRole('alert')).toHaveTextContent(/failed to save answer/i);
    expect(option).not.toHaveClass('border-blue-600');
  });

  it('navigates between questions and shows saved selection', async () => {
    mockedGetAttemptState.mockResolvedValueOnce(stateWithQ1());
    const user = userEvent.setup();
    renderPage();
    expect(await screen.findByText('What is DI?')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Next' }));
    expect(await screen.findByText('What is GC?')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Garbage Collection' })).toHaveClass('border-blue-600');
    await user.click(screen.getByRole('button', { name: 'Prev' }));
    expect(await screen.findByText('What is DI?')).toBeInTheDocument();
  });

  it('renders placeholder when question has no options', async () => {
    mockedGetAttemptState.mockResolvedValueOnce(stateWithQ1({ answers: [] }));
    renderPage();
    expect(await screen.findByText(/no answer options for this question/i)).toBeInTheDocument();
  });

  it('shows submit on last question with unanswered hint and navigates to result', async () => {
    const state = stateWithQ1({ selectedAnswerId: 10 });
    state.questions[1].selectedAnswerId = null;
    mockedGetAttemptState.mockResolvedValueOnce(state);
    mockedSubmitAttempt.mockResolvedValueOnce(RESULT);
    const user = userEvent.setup();
    renderPage();
    expect(await screen.findByText('What is DI?')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Next' }));
    expect(await screen.findByText('What is GC?')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Next' })).toBeNull();
    expect(screen.getByText(/1 unanswered will be marked incorrect/i)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Submit' }));
    expect(await screen.findByText('RESULT')).toBeInTheDocument();
    expect(submitAttempt).toHaveBeenCalledWith(42);
  });

  it('prevents double submit', async () => {
    mockedGetAttemptState.mockResolvedValueOnce(stateWithQ1({ selectedAnswerId: 10 }));
    mockedSubmitAttempt.mockImplementationOnce(() => new Promise(() => {}));
    const user = userEvent.setup();
    renderPage();
    expect(await screen.findByText('What is DI?')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Next' }));
    const submit = await screen.findByRole('button', { name: 'Submit' });
    await user.click(submit);
    expect(submit).toBeDisabled();
    await user.click(submit);
    expect(submitAttempt).toHaveBeenCalledTimes(1);
  });

  it('redirects to result when attempt already submitted', async () => {
    mockedGetAttemptState.mockResolvedValueOnce({ ...stateWithQ1(), status: 'SUBMITTED' });
    renderPage();
    expect(await screen.findByText('RESULT')).toBeInTheDocument();
    expect(screen.queryByText('What is DI?')).toBeNull();
  });

  it('redirects to result when saving hits 409', async () => {
    mockedGetAttemptState.mockResolvedValueOnce(stateWithQ1());
    mockedSaveAnswer.mockRejectedValueOnce(
      new AxiosError('conflict', AxiosError.ERR_BAD_REQUEST, undefined, undefined, {
        status: 409,
      } as never),
    );
    const user = userEvent.setup();
    renderPage();
    const option = await screen.findByRole('button', { name: 'Dependency Injection' });
    await user.click(option);
    expect(await screen.findByText('RESULT')).toBeInTheDocument();
  });
});
