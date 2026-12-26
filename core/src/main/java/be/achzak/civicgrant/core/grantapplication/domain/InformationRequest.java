package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationErrorCode.QUESTION_REQUIRED;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationErrorCode.QUESTION_TOO_LONG;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationErrorCode.REPLY_DATE_TOO_LATE;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationErrorCode.REPLY_DATE_TOO_SOON;

import be.achzak.civicgrant.core.common.domain.error.BusinessRuleViolationException;
import be.achzak.civicgrant.core.common.domain.identity.UserId;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public record InformationRequest(
        UserId requestedBy,
        String question,
        Instant replyBy,
        Instant requestedAt,
        @Nullable InformationReply reply) {

    public static final int MAX_QUESTION_LENGTH = 4_000;

    // The end of a day in Brussels, 7 to 30 days from today, with an hour to spare for a change of the clocks.
    private static final Duration SHORTEST_TIME_TO_REPLY = Duration.ofDays(7).minusHours(1);
    private static final Duration LONGEST_TIME_TO_REPLY = Duration.ofDays(31).plusHours(1);

    public InformationRequest {
        Objects.requireNonNull(requestedBy, "requestedBy");
        Objects.requireNonNull(question, "question");
        Objects.requireNonNull(replyBy, "replyBy");
        Objects.requireNonNull(requestedAt, "requestedAt");
    }

    public static InformationRequest ask(UserId requestedBy, String question, Instant replyBy, Instant requestedAt) {
        String validQuestion = RequiredText.strip(question, MAX_QUESTION_LENGTH, QUESTION_REQUIRED, QUESTION_TOO_LONG);
        if (replyBy.isBefore(requestedAt.plus(SHORTEST_TIME_TO_REPLY))) {
            throw new BusinessRuleViolationException(
                    REPLY_DATE_TOO_SOON, "An applicant gets at least 7 days to reply, not until " + replyBy);
        }
        if (replyBy.isAfter(requestedAt.plus(LONGEST_TIME_TO_REPLY))) {
            throw new BusinessRuleViolationException(
                    REPLY_DATE_TOO_LATE, "An applicant gets at most 30 days to reply, not until " + replyBy);
        }
        return new InformationRequest(requestedBy, validQuestion, replyBy, requestedAt, null);
    }

    InformationRequest answeredWith(InformationReply given) {
        return new InformationRequest(requestedBy, question, replyBy, requestedAt, given);
    }

    public boolean isOverdueAt(Instant moment) {
        return !moment.isBefore(replyBy);
    }
}
