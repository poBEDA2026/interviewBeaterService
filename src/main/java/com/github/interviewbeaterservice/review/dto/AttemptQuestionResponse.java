package com.github.interviewbeaterservice.review.dto;

import java.util.List;

/**
 * Состояние одного вопроса внутри попытки ревью: позиция, заголовок,
 * варианты ответов, выбранный пользователем вариант (если есть),
 * а после сабмита — корректность выбора и правильный вариант.
 *
 * @param questionId идентификатор вопроса
 * @param position позиция вопроса внутри подборки
 * @param title заголовок вопроса
 * @param answers варианты ответа на вопрос
 * @param selectedAnswerId идентификатор выбранного пользователем варианта, либо null
 * @param isCorrect признак правильности выбора: null пока попытка идёт,
 *                  false для неверного или пропущенного ответа после сабмита
 * @param correctAnswerId идентификатор правильного варианта (только после сабмита)
 */
public record AttemptQuestionResponse(
    Long questionId,
    int position,
    String title,
    List<AnswerOptionResponse> answers,
    Long selectedAnswerId,
    Boolean isCorrect,
    Long correctAnswerId
) {

}
