import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { AuthBootstrapper } from '@/auth/AuthBootstrapper';
import { ProtectedRoute } from '@/auth/ProtectedRoute';
import { LoginPage } from '@/pages/LoginPage';
import { SignupPage } from '@/pages/SignupPage';
import { HomePage } from '@/pages/HomePage';
import { QuestionPage } from '@/pages/QuestionPage';
import { ReviewSetsPage } from '@/pages/ReviewSetsPage';
import { ReviewAttemptPage } from '@/pages/ReviewAttemptPage';

export function App() {
  return (
    <BrowserRouter>
      <AuthBootstrapper>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/signup" element={<SignupPage />} />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <HomePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/questions/:id"
            element={
              <ProtectedRoute>
                <QuestionPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/review-sets"
            element={
              <ProtectedRoute>
                <ReviewSetsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/review-sets/:setId/attempt"
            element={
              <ProtectedRoute>
                <ReviewAttemptPage />
              </ProtectedRoute>
            }
          />
          <Route path="*" element={<LoginPage />} />
        </Routes>
      </AuthBootstrapper>
    </BrowserRouter>
  );
}
