import { api } from './client';

export interface ReviewAnswerOption {
  id: number;
  text: string;
}

export interface ReviewSetItem {
  position: number;
  questionId: number;
  questionTitle: string;
  answers: ReviewAnswerOption[];
}

export interface ReviewSet {
  id: number;
  title: string;
  description: string | null;
  questionCount: number;
  createdAt: string;
  items: ReviewSetItem[];
}

export type AttemptStatus = 'IN_PROGRESS' | 'SUBMITTED';

export interface StartAttemptResponse {
  attemptId: number;
  setId: number;
  setTitle: string;
  status: AttemptStatus;
  startedAt: string;
  totalQuestions: number;
}

export interface AttemptQuestion {
  questionId: number;
  position: number;
  title: string;
  answers: ReviewAnswerOption[];
  selectedAnswerId: number | null;
  isCorrect: boolean | null;
  correctAnswerId: number | null;
}

export interface AttemptState {
  attemptId: number;
  setId: number;
  status: AttemptStatus;
  totalQuestions: number;
  startedAt: string;
  questions: AttemptQuestion[];
}

export interface PreviousAttemptInfo {
  attemptId: number;
  correctCount: number;
  percentage: number;
  submittedAt: string;
}

export interface ImprovementInfo {
  absoluteDelta: number;
  percentageDelta: number;
}

export interface AttemptResult {
  attemptId: number;
  setId: number;
  setTitle: string;
  totalQuestions: number;
  correctCount: number;
  percentage: number;
  submittedAt: string | null;
  previousAttempt: PreviousAttemptInfo | null;
  improvement: ImprovementInfo | null;
}

export async function listReviewSets(): Promise<ReviewSet[]> {
  const { data } = await api.get<ReviewSet[]>('/review-sets');
  return data;
}

export async function startAttempt(setId: number): Promise<StartAttemptResponse> {
  const { data } = await api.post<StartAttemptResponse>(`/review-sets/${setId}/attempts`);
  return data;
}

export async function getAttemptState(attemptId: number): Promise<AttemptState> {
  const { data } = await api.get<AttemptState>(`/attempts/${attemptId}`);
  return data;
}

export async function saveAnswer(
  attemptId: number,
  questionId: number,
  answerId: number,
): Promise<{ answerId: number; questionId: number }> {
  const { data } = await api.post<{ answerId: number; questionId: number }>(
    `/attempts/${attemptId}/answers`,
    { questionId, answerId },
  );
  return data;
}

export async function submitAttempt(attemptId: number): Promise<AttemptResult> {
  const { data } = await api.post<AttemptResult>(`/attempts/${attemptId}/submit`);
  return data;
}

export async function getAttemptResult(attemptId: number): Promise<AttemptResult> {
  const { data } = await api.get<AttemptResult>(`/attempts/${attemptId}/result`);
  return data;
}
