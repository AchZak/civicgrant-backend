package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationErrorCode.ANSWER_REQUIRED;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationErrorCode.ANSWER_TOO_LONG;

import java.time.Instant;
import java.util.Objects;

public record InformationReply(String answer, Instant repliedAt) {

    public static final int MAX_ANSWER_LENGTH = 4_000;

    public InformationReply {
        Objects.requireNonNull(answer, "answer");
        Objects.requireNonNull(repliedAt, "repliedAt");
    }

    static InformationReply give(String answer, Instant repliedAt) {
        return new InformationReply(
                RequiredText.strip(answer, MAX_ANSWER_LENGTH, ANSWER_REQUIRED, ANSWER_TOO_LONG), repliedAt);
    }
}
