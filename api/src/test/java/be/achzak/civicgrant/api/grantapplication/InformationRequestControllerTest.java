package be.achzak.civicgrant.api.grantapplication;

import static be.achzak.civicgrant.api.grantapplication.GrantApplicationFixtures.APPLICATION_ID;
import static be.achzak.civicgrant.api.grantapplication.GrantApplicationFixtures.INFORMATION_REQUESTED_AT;
import static be.achzak.civicgrant.api.grantapplication.GrantApplicationFixtures.REPLIED_AT;
import static be.achzak.civicgrant.api.grantapplication.GrantApplicationFixtures.REPLY_BY;
import static be.achzak.civicgrant.api.grantapplication.GrantApplicationFixtures.aSubmittedApplication;
import static be.achzak.civicgrant.api.grantapplication.GrantApplicationFixtures.anApplicationAwaitingInformation;
import static be.achzak.civicgrant.api.grantapplication.GrantApplicationFixtures.anApplicationWithAReply;
import static be.achzak.civicgrant.api.security.AccessTokens.accessToken;
import static be.achzak.civicgrant.api.security.AccessTokens.actor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import be.achzak.civicgrant.api.security.ApiWebMvcTest;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationQuery;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ReplyToInformationRequestCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ReplyToInformationRequestUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationUseCase;
import java.time.Instant;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@ApiWebMvcTest(InformationRequestController.class)
@DisplayName("Information request endpoints")
class InformationRequestControllerTest {

    private static final String REQUEST = "/api/v1/applications/" + APPLICATION_ID.value() + "/informationRequest";
    private static final String REPLY = REQUEST + "/reply";
    private static final String QUESTION = "Waar zijn de statuten van de vzw?";
    private static final String ANSWER = "De statuten zitten bij de documenten.";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private RequestInformationUseCase requestInformation;

    @MockitoBean
    private ReplyToInformationRequestUseCase replyToInformationRequest;

    @MockitoBean
    private GetApplicationUseCase getApplication;

    @Nested
    @DisplayName("Requesting information")
    class Requesting {

        @Test
        @DisplayName("asks the question and answers 201 with its absolute location and the request read back")
        void asksTheQuestionAndAnswers201() {
            // given
            given(getApplication.get(new GetApplicationQuery(APPLICATION_ID, actor(Role.ASSESSOR))))
                    .willReturn(anApplicationAwaitingInformation());

            // when
            MvcTestResult result = mvc.post()
                    .uri(REQUEST)
                    .with(accessToken(Role.ASSESSOR))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"question": "Waar zijn de statuten van de vzw?", "replyBy": "2026-05-07T00:00:00+02:00"}
                            """)
                    .exchange();

            // then
            then(requestInformation)
                    .should()
                    .request(new RequestInformationCommand(APPLICATION_ID, QUESTION, REPLY_BY, actor(Role.ASSESSOR)));
            assertThat(result).hasStatus(HttpStatus.CREATED);
            assertThat(result).headers().hasValue("Location", "http://localhost" + REQUEST);
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.question")
                    .asString()
                    .isEqualTo(QUESTION);
            assertThatMoment(result, "$.replyBy", REPLY_BY);
            assertThatMoment(result, "$.requestedAt", INFORMATION_REQUESTED_AT);
        }
    }

    @Nested
    @DisplayName("Getting the request")
    class Getting {

        @Test
        @DisplayName("returns the request, without a reply as long as there's none")
        void returnsTheRequestWithoutAReply() {
            // given
            given(getApplication.get(new GetApplicationQuery(APPLICATION_ID, actor(Role.APPLICANT))))
                    .willReturn(anApplicationAwaitingInformation());

            // when
            MvcTestResult result =
                    mvc.get().uri(REQUEST).with(accessToken(Role.APPLICANT)).exchange();

            // then
            assertThat(result).hasStatus(HttpStatus.OK);
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.question")
                    .asString()
                    .isEqualTo(QUESTION);
            assertThat(result).bodyJson().doesNotHavePath("$.reply");
        }

        @Test
        @DisplayName("returns the request with its reply")
        void returnsTheRequestWithItsReply() {
            // given
            given(getApplication.get(new GetApplicationQuery(APPLICATION_ID, actor(Role.ASSESSOR))))
                    .willReturn(anApplicationWithAReply());

            // when
            MvcTestResult result =
                    mvc.get().uri(REQUEST).with(accessToken(Role.ASSESSOR)).exchange();

            // then
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.reply.answer")
                    .asString()
                    .isEqualTo(ANSWER);
            assertThatMoment(result, "$.reply.repliedAt", REPLIED_AT);
        }

        @Test
        @DisplayName("returns 404 resourceNotFound when nothing was asked")
        void returns404WhenNothingWasAsked() {
            // given
            given(getApplication.get(new GetApplicationQuery(APPLICATION_ID, actor(Role.APPLICANT))))
                    .willReturn(aSubmittedApplication());

            // when
            MvcTestResult result =
                    mvc.get().uri(REQUEST).with(accessToken(Role.APPLICANT)).exchange();

            // then
            assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.type")
                    .asString()
                    .isEqualTo("urn:problem-type:belgif:resourceNotFound");
        }
    }

    @Nested
    @DisplayName("Replying")
    class Replying {

        @Test
        @DisplayName("gives the answer and answers 201 with its absolute location and the reply read back")
        void givesTheAnswerAndAnswers201() {
            // given
            given(getApplication.get(new GetApplicationQuery(APPLICATION_ID, actor(Role.APPLICANT))))
                    .willReturn(anApplicationWithAReply());

            // when
            MvcTestResult result = mvc.post()
                    .uri(REPLY)
                    .with(accessToken(Role.APPLICANT))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"answer": "De statuten zitten bij de documenten."}
                            """)
                    .exchange();

            // then
            then(replyToInformationRequest)
                    .should()
                    .reply(new ReplyToInformationRequestCommand(APPLICATION_ID, ANSWER, actor(Role.APPLICANT)));
            assertThat(result).hasStatus(HttpStatus.CREATED);
            assertThat(result).headers().hasValue("Location", "http://localhost" + REPLY);
            assertThat(result).bodyJson().extractingPath("$.answer").asString().isEqualTo(ANSWER);
            assertThatMoment(result, "$.repliedAt", REPLIED_AT);
        }

        @Test
        @DisplayName("returns 404 resourceNotFound while nobody replied")
        void returns404WhileNobodyReplied() {
            // given
            given(getApplication.get(new GetApplicationQuery(APPLICATION_ID, actor(Role.ASSESSOR))))
                    .willReturn(anApplicationAwaitingInformation());

            // when
            MvcTestResult result =
                    mvc.get().uri(REPLY).with(accessToken(Role.ASSESSOR)).exchange();

            // then
            assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        }
    }

    private static void assertThatMoment(MvcTestResult result, String path, Instant expected) {
        assertThat(result)
                .bodyJson()
                .extractingPath(path)
                .asString()
                .satisfies(text ->
                        assertThat(OffsetDateTime.parse(text).toInstant()).isEqualTo(expected));
    }
}
