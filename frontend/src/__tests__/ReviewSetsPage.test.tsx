import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ReviewSetsPage } from '@/pages/ReviewSetsPage';

vi.mock('@/api/review', () => ({
  listReviewSets: vi.fn(),
}));
import { listReviewSets } from '@/api/review';
const mockedListReviewSets = vi.mocked(listReviewSets);

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/review-sets']}>
      <Routes>
        <Route path="/review-sets" element={<ReviewSetsPage />} />
        <Route path="/review-sets/:setId/attempt" element={<div>ATTEMPT</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('ReviewSetsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders review sets with link to start', async () => {
    mockedListReviewSets.mockResolvedValueOnce([
      {
        id: 1,
        title: 'Core Java',
        description: 'Basics',
        questionCount: 3,
        createdAt: '2026-10-13T10:00:00Z',
        items: [],
      },
    ]);
    renderPage();
    expect(await screen.findByText('Core Java')).toBeInTheDocument();
    expect(screen.getByText('Basics')).toBeInTheDocument();
    expect(screen.getByText('3 questions')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /start/i })).toHaveAttribute(
      'href',
      '/review-sets/1/attempt',
    );
  });

  it('shows error when loading fails', async () => {
    mockedListReviewSets.mockRejectedValueOnce(new Error('boom'));
    renderPage();
    expect(await screen.findByRole('alert')).toHaveTextContent(/failed to load review sets/i);
  });

  it('shows empty state when no review sets exist', async () => {
    mockedListReviewSets.mockResolvedValueOnce([]);
    renderPage();
    expect(await screen.findByText(/no review sets yet/i)).toBeInTheDocument();
  });
});
