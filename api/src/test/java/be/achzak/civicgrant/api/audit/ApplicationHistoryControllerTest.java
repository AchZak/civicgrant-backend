package be.achzak.civicgrant.api.audit;

import static be.achzak.civicgrant.api.security.AccessTokens.accessToken;
import static be.achzak.civicgrant.api.security.AccessTokens.actor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import be.achzak.civicgrant.api.security.ApiWebMvcTest;
import be.achzak.civicgrant.core.audit.application.port.in.HistoryEntry;
import be.achzak.civicgrant.core.audit.application.port.in.HistoryStep;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryQuery;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryUseCase;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@ApiWebMvcTest(ApplicationHistoryController.class)
@DisplayName("Application history endpoint")
class ApplicationHistoryControllerTest {

    private static final Instant SUBMITTED_AT = Instant.parse("2026-04-01T10:00:00Z");

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ListApplicationHistoryUseCase listApplicationHistory;

    @Test
    @DisplayName("answers the caller's view of the history as items, each with its step and moment")
    void answersTheHistoryAsItemsWithTheirStepAndMoment() {
        // given
        ApplicationId application = ApplicationId.generate();
        given(listApplicationHistory.list(new ListApplicationHistoryQuery(application, actor(Role.APPLICANT))))
                .willReturn(List.of(
                        new HistoryEntry(HistoryStep.SUBMITTED, SUBMITTED_AT),
                        new HistoryEntry(HistoryStep.RECEIPT_EMAILED, SUBMITTED_AT.plusSeconds(3))));

        // when
        MvcTestResult result = mvc.get()
                .uri("/api/v1/applications/{applicationId}/history", application.value())
                .with(accessToken(Role.APPLICANT))
                .exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.items[*].step")
                .isEqualTo(List.of("SUBMITTED", "RECEIPT_EMAILED"));
        assertThat(result)
                .bodyJson()
                .extractingPath("$.items[1].occurredAt")
                .asString()
                .satisfies(moment ->
                        assertThat(OffsetDateTime.parse(moment).toInstant()).isEqualTo(SUBMITTED_AT.plusSeconds(3)));
    }
}
