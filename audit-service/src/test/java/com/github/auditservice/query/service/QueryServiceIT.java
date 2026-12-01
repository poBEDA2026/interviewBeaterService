package com.github.auditservice.query.service;

import com.github.auditservice.TestDbConfig;
import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.ingestion.service.IngestionService;
import com.github.auditservice.query.dto.AuditEventFilter;
import com.github.auditservice.query.dto.AuditEventView;
import com.github.auditservice.query.dto.PageResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Проверки получения событий
 */
@SpringBootTest(properties = {
        "audit.security.ingest-key=test-ingest",
        "audit.security.query-key=test-query"
})
@Import(TestDbConfig.class)
@Transactional
class QueryServiceIT {

    @Autowired
    private QueryService queryService;

    @Autowired
    private IngestionService ingestionService;

    @DisplayName("Фильтр по serviceName возвращает только события этого сервиса")
    @Test
    void filterByServiceNameReturnsOnlyIts() {
        Seed seed = seed();

        PageResponse<AuditEventView> page = queryService.findEvents(
                new AuditEventFilter("svc-a", null, null, null, null), 0, 20);

        assertThat(page.totalElements()).isEqualTo(2);
        assertThat(page.content()).extracting(AuditEventView::eventId)
                .containsExactly(seed.e2(), seed.e1());
    }

    @DisplayName("Окно occurredAt возвращает только события, попавшие в интервал")
    @Test
    void filterByOccurredAtWindowReturnsMatchingEvents() {
        Seed seed = seed();

        PageResponse<AuditEventView> page = queryService.findEvents(
                new AuditEventFilter(null, null, null, seed.t2(), seed.t3()), 0, 20);

        assertThat(page.content()).extracting(AuditEventView::eventId)
                .containsExactly(seed.e3(), seed.e2());
    }

    @DisplayName("Фильтр по actorUserId возвращает только события этого пользователя")
    @Test
    void filterByActorUserIdReturnsOnlyHis() {
        Seed seed = seed();

        PageResponse<AuditEventView> page = queryService.findEvents(
                new AuditEventFilter(null, null, "user-1", null, null), 0, 20);

        assertThat(page.totalElements()).isEqualTo(2);
        assertThat(page.content()).extracting(AuditEventView::eventId)
                .containsExactly(seed.e2(), seed.e1());
    }

    @DisplayName("Пустой фильтр возвращает все засеянные события, отсортированные по occurredAt по убыванию")
    @Test
    void emptyFilterReturnsAllSeedsSortedByOccurredAtDesc() {
        Seed seed = seed();

        PageResponse<AuditEventView> page = queryService.findEvents(
                new AuditEventFilter(null, null, null, null, null), 0, 100);

        List<UUID> ours = page.content().stream()
                .map(AuditEventView::eventId)
                .filter(seed.ids()::contains)
                .toList();
        assertThat(ours).containsExactly(seed.e3(), seed.e2(), seed.e1());
    }

    @DisplayName("from позже to отвергается IllegalArgumentException")
    @Test
    void fromAfterToThrowsIllegalArgument() {
        Seed seed = seed();

        assertThatThrownBy(() -> queryService.findEvents(
                new AuditEventFilter(null, null, null, seed.t3(), seed.t1()), 0, 20))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @DisplayName("Поиск по eventId возвращает представление события")
    @Test
    void findByEventIdReturnsView() {
        UUID eventId = UUID.randomUUID();
        AuditEvent event = event(eventId, Instant.now().minusSeconds(90), "svc-a", "USER_LOGIN", "user-1");
        ingestionService.ingest(List.of(event));

        AuditEventView view = queryService.findByEventId(eventId).orElseThrow();

        assertThat(view.eventId()).isEqualTo(eventId);
        assertThat(view.actorUserId()).isEqualTo("user-1");
        assertThat(view.subjectType()).isEqualTo("question");
        assertThat(view.subjectId()).isEqualTo("q-17");
    }

    /**
     * Засев трёх событий с временами по возрастанию t1, t2, t3: два от svc-a (user-1)
     * и одно от svc-b (user-2).
     *
     * @return засеянные идентификаторы и времена {@link Seed}
     */
    private Seed seed() {
        UUID e1 = UUID.randomUUID();
        UUID e2 = UUID.randomUUID();
        UUID e3 = UUID.randomUUID();
        Instant t1 = Instant.now().minusSeconds(180);
        Instant t2 = Instant.now().minusSeconds(120);
        Instant t3 = Instant.now().minusSeconds(60);
        ingestionService.ingest(List.of(
                event(e1, t1, "svc-a", "USER_LOGIN", "user-1"),
                event(e2, t2, "svc-a", "QUESTION_VIEWED", "user-1"),
                event(e3, t3, "svc-b", "USER_LOGIN", "user-2")));
        return new Seed(e1, e2, e3, t1, t2, t3);
    }

    /**
     * Сборка валидного события с заданными полями.
     *
     * @param eventId идентификатор события
     * @param occurredAt время возникновения события
     * @param serviceName имя сервиса-источника
     * @param eventType тип события
     * @param actorUserId идентификатор пользователя-актёра
     * @return заполненное событие {@link AuditEvent}
     */
    private AuditEvent event(UUID eventId, Instant occurredAt, String serviceName, String eventType,
                             String actorUserId) {
        AuditEvent event = new AuditEvent();
        event.setEventId(eventId);
        event.setSchemaVersion(1);
        event.setOccurredAt(occurredAt);
        event.setServiceName(serviceName);
        event.setEventType(eventType);
        event.setActorUserId(actorUserId);
        event.setSubjectType("question");
        event.setSubjectId("q-17");
        return event;
    }

    /**
     * Засеянные идентификаторы событий и их времена.
     */
    private record Seed(UUID e1, UUID e2, UUID e3, Instant t1, Instant t2, Instant t3) {
        List<UUID> ids() {
            return List.of(e1, e2, e3);
        }
    }
}
