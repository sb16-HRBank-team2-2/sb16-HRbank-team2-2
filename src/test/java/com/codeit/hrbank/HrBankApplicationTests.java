package com.codeit.hrbank;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.auditing.AuditingHandler;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:hr-bank-application;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "hrbank.backup.cron=-"
})
class HrBankApplicationTests {

    private static final String JPA_AUDITING_HANDLER_BEAN_NAME = "jpaAuditingHandler";

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("애플리케이션 컨텍스트가 정상적으로 로드되고 HrBankApplication 빈이 등록된다")
    void contextLoads() {
        // given
        Class<HrBankApplication> applicationClass = HrBankApplication.class;

        // when
        HrBankApplication application = applicationContext.getBean(applicationClass);

        // then
        assertNotNull(application);
    }

    @Test
    @DisplayName("@EnableJpaAuditing이 적용되어 jpaAuditingHandler 빈이 AuditingHandler 타입으로 등록된다")
    void jpaAuditingHandlerIsRegistered() {
        // given
        String beanName = JPA_AUDITING_HANDLER_BEAN_NAME;

        // when
        boolean containsBean = applicationContext.containsBean(beanName);
        Object auditingHandler = applicationContext.getBean(beanName);

        // then
        assertTrue(containsBean);
        assertTrue(auditingHandler instanceof AuditingHandler);
        assertSame(auditingHandler, applicationContext.getBean(AuditingHandler.class));
    }
}
