package com.github.auditservice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Смоук-тест приложения на реальном PostgreSQL: контекст поднимается, health-эндпоинт отвечает.
 */
@SpringBootTest(properties = {
        "audit.security.ingest-key=test-ingest",
        "audit.security.query-key=test-query"
})
@AutoConfigureMockMvc
@Import(TestDbConfig.class)
class AuditServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @DisplayName("Проверка, что GET /actuator/health возвращает 200 и содержит поле status")
    @Test
    void healthReturns200() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").exists());
    }
}
