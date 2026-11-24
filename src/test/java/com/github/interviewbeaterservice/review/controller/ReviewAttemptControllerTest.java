package com.github.interviewbeaterservice.review.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.interviewbeaterservice.answer.entity.Answer;
import com.github.interviewbeaterservice.answer.repository.AnswerRepository;
import com.github.interviewbeaterservice.auth.AuthContext;
import com.github.interviewbeaterservice.auth.JwtAuthFilter;
import com.github.interviewbeaterservice.question.entity.Question;
import com.github.interviewbeaterservice.question.repository.QuestionRepository;
import com.github.interviewbeaterservice.review.entity.AttemptStatus;
import com.github.interviewbeaterservice.review.entity.ReviewAnswer;
import com.github.interviewbeaterservice.review.entity.ReviewAttempt;
import com.github.interviewbeaterservice.review.entity.ReviewSet;
import com.github.interviewbeaterservice.review.entity.ReviewSetItem;
import com.github.interviewbeaterservice.review.exception.ReviewAttemptAlreadySubmittedException;
import com.github.interviewbeaterservice.review.exception.ReviewAttemptNotFoundException;
import com.github.interviewbeaterservice.review.repository.ReviewAnswerRepository;
import com.github.interviewbeaterservice.review.repository.ReviewSetItemRepository;
import com.github.interviewbeaterservice.review.service.ReviewAttemptService;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Тесты HTTP-слоя контроллера {@link ReviewAttemptController}: разбор контекста
 * авторизации, сериализация ответов и маппинг доменных исключений в коды ответа.
 */
@WebMvcTest(controllers = ReviewAttemptController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@AutoConfigureMockMvc(addFilters = false)
class ReviewAttemptControllerTest {

  @Autowired
  MockMvc mockMvc;
  @MockitoBean
  ReviewAttemptService service;
  @MockitoBean
  ReviewSetItemRepository itemRepository;
  @MockitoBean
  ReviewAnswerRepository answerRepository;
  @MockitoBean
  QuestionRepository questionRepository;
  @MockitoBean
  AnswerRepository answerRepository2;

  @AfterEach
  void clear() {
    AuthContext.clear();
  }

  @Test
  @DisplayName("Старт попытки возвращает 200 с идентификатором, статусом и числом вопросов")
  void startAttemptReturns200() throws Exception {
    AuthContext.set(1L);
    when(service.startAttempt(1L, 7L)).thenReturn(attemptWithId(42L, 5));
    mockMvc.perform(post("/review-sets/7/attempts"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.attemptId").value(42))
        .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
        .andExpect(jsonPath("$.totalQuestions").value(5));
  }

  @Test
  @DisplayName("Старт попытки без пользователя в контексте авторизации возвращает 401")
  void startAttemptReturns401WithoutUser() throws Exception {
    // AuthContext пуст
    mockMvc.perform(post("/review-sets/7/attempts"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Сохранение ответа для несуществующей попытки возвращает 404")
  void saveAnswerReturns404WhenAttemptMissing() throws Exception {
    AuthContext.set(1L);
    when(service.saveAnswer(any(), any(), any(), any()))
        .thenThrow(new ReviewAttemptNotFoundException(42L));
    String body = new ObjectMapper().writeValueAsString(Map.of("questionId", 1, "answerId", 2));
    mockMvc.perform(post("/api/attempts/42/answers")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Сохранение ответа в уже сабмитнутую попытку возвращает 409")
  void saveAnswerReturns409WhenAlreadySubmitted() throws Exception {
    AuthContext.set(1L);
    when(service.saveAnswer(any(), any(), any(), any()))
        .thenThrow(new ReviewAttemptAlreadySubmittedException(42L));
    String body = new ObjectMapper().writeValueAsString(Map.of("questionId", 1, "answerId", 2));
    mockMvc.perform(post("/attempts/42/answers")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isConflict());
  }

  @Test
  @DisplayName("Сохранение ответа с пустыми обязательными полями возвращает 400")
  void saveAnswerValidationError400() throws Exception {
    AuthContext.set(1L);
    String body = """
        {"questionId":null,"answerId":null}
        """;
    mockMvc.perform(post("/attempts/42/answers")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("Сабмит попытки возвращает 200 с числом верных ответов и процентом")
  void submitReturnsResult() throws Exception {
    AuthContext.set(1L);
    ReviewAttempt a = attemptWithId(42L, 5);
    a.setStatus(AttemptStatus.SUBMITTED);
    a.setCorrectCount(3);
    a.setSubmittedAt(java.time.Instant.now());
    when(service.submit(1L, 42L)).thenReturn(
        new ReviewAttemptService.SubmitResult(a, Optional.empty(), 3, 60.0));
    mockMvc.perform(post("/attempts/42/submit"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.correctCount").value(3))
        .andExpect(jsonPath("$.percentage").value(60.0));
  }

  @Test
  @DisplayName("Сабмит попытки другого пользователя возвращает 404")
  void submitOnForeignReturns404() throws Exception {
    AuthContext.set(1L);
    when(service.submit(1L, 42L))
        .thenThrow(new ReviewAttemptNotFoundException(42L));
    mockMvc.perform(post("/attempts/42/submit"))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Состояние сабмитнутой попытки содержит корректность и правильные ответы")
  void stateReturnsCorrectnessWhenSubmitted() throws Exception {
    AuthContext.set(1L);
    Question q1 = questionWithId(1L, "Q1");
    Question q2 = questionWithId(2L, "Q2");
    Answer a10 = answerWithId(10L, "Right", true);
    Answer a12 = answerWithId(12L, "Wrong", false);
    Answer a20 = answerWithId(20L, "Right2", true);
    Answer a22 = answerWithId(22L, "Wrong2", false);
    ReviewAnswer ra1 = ReviewAnswer.builder().attempt(null).question(q1).answer(a10).build();
    ra1.setIsCorrect(true);
    ReviewAnswer ra2 = ReviewAnswer.builder().attempt(null).question(q2).answer(a20).build();
    ra2.setIsCorrect(false);

    ReviewAttempt a = attemptWithIdAndSetId(42L, 2, 7L);
    a.setStatus(AttemptStatus.SUBMITTED);
    when(service.getState(1L, 42L)).thenReturn(a);
    when(itemRepository.findAllBySetIdOrderByPositionAsc(7L)).thenReturn(List.of(
        ReviewSetItem.builder().position(0).question(q1).build(),
        ReviewSetItem.builder().position(1).question(q2).build()));
    when(questionRepository.findById(1L)).thenReturn(Optional.of(q1));
    when(questionRepository.findById(2L)).thenReturn(Optional.of(q2));
    when(answerRepository2.findAllByQuestionId(1L)).thenReturn(List.of(a10, a12));
    when(answerRepository2.findAllByQuestionId(2L)).thenReturn(List.of(a20, a22));
    when(answerRepository.findAllByAttemptId(42L)).thenReturn(List.of(ra1, ra2));

    mockMvc.perform(get("/attempts/42"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SUBMITTED"))
        .andExpect(jsonPath("$.questions[0].selectedAnswerId").value(10))
        .andExpect(jsonPath("$.questions[0].isCorrect").value(true))
        .andExpect(jsonPath("$.questions[0].correctAnswerId").value(10))
        .andExpect(jsonPath("$.questions[1].selectedAnswerId").value(org.hamcrest.Matchers.nullValue()))
        .andExpect(jsonPath("$.questions[1].isCorrect").value(false))
        .andExpect(jsonPath("$.questions[1].correctAnswerId").value(20));
  }

  @Test
  @DisplayName("Состояние идущей попытки не раскрывает корректность ответов")
  void stateHidesCorrectnessWhenInProgress() throws Exception {
    AuthContext.set(1L);
    Question q1 = questionWithId(1L, "Q1");
    Question q2 = questionWithId(2L, "Q2");
    Answer a10 = answerWithId(10L, "Right", true);
    Answer a11 = answerWithId(11L, "Wrong", false);
    ReviewAnswer ra1 = ReviewAnswer.builder().attempt(null).question(q1).answer(a11).build();

    ReviewAttempt a = attemptWithIdAndSetId(42L, 2, 7L);
    when(service.getState(1L, 42L)).thenReturn(a);
    when(itemRepository.findAllBySetIdOrderByPositionAsc(7L)).thenReturn(List.of(
        ReviewSetItem.builder().position(0).question(q1).build(),
        ReviewSetItem.builder().position(1).question(q2).build()));
    when(questionRepository.findById(1L)).thenReturn(Optional.of(q1));
    when(questionRepository.findById(2L)).thenReturn(Optional.of(q2));
    when(answerRepository2.findAllByQuestionId(1L)).thenReturn(List.of(a10, a11));
    when(answerRepository2.findAllByQuestionId(2L)).thenReturn(List.of());
    when(answerRepository.findAllByAttemptId(42L)).thenReturn(List.of(ra1));

    mockMvc.perform(get("/attempts/42"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
        .andExpect(jsonPath("$.questions[0].selectedAnswerId").value(11))
        .andExpect(jsonPath("$.questions[0].isCorrect").value(org.hamcrest.Matchers.nullValue()))
        .andExpect(jsonPath("$.questions[0].correctAnswerId").value(org.hamcrest.Matchers.nullValue()));
  }

  private static Question questionWithId(Long id, String title) {
    Question q = Question.builder().title(title).build();
    setId(q, id);
    return q;
  }

  private static Answer answerWithId(Long id, String text, boolean correct) {
    Answer a = Answer.builder().text(text).isCorrect(correct).build();
    setId(a, id);
    return a;
  }

  private static ReviewAttempt attemptWithIdAndSetId(Long id, int total, Long setId) {
    ReviewSet s = ReviewSet.builder().title("S").build();
    setId(s, setId);
    ReviewAttempt a = ReviewAttempt.builder()
        .user(new com.github.interviewbeaterservice.user.entity.User())
        .set(s).totalQuestions(total).build();
    setId(a, id);
    return a;
  }

  private static ReviewAttempt attemptWithId(Long id, int total) {
    ReviewSet s = ReviewSet.builder().title("S").build();
    ReviewAttempt a = ReviewAttempt.builder()
        .user(new com.github.interviewbeaterservice.user.entity.User())
        .set(s).totalQuestions(total).build();
    setId(a, id);
    return a;
  }

  private static void setId(Object target, Long id) {
    try {
      Field f = target.getClass().getDeclaredField("id");
      f.setAccessible(true);
      f.set(target, id);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}
