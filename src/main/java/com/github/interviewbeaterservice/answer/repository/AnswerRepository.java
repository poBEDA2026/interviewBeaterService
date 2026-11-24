package com.github.interviewbeaterservice.answer.repository;

import com.github.interviewbeaterservice.answer.entity.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnswerRepository extends JpaRepository<Answer, Long> {

    /**
     * Получить список ответов на вопрос
     * @param questionId ID вопроса
     * @return Список ответов
     */
    List<Answer> findAllByQuestionId(Long questionId);

    /**
     * Найти первый правильный ответ на вопрос
     * @param questionId ID вопроса
     * @return Первый правильный ответ, если он есть
     */
    Optional<Answer> findFirstByQuestionIdAndIsCorrectTrue(Long questionId);
}