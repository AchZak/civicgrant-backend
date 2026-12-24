package be.achzak.civicgrant.core.fundingcall.domain;

import static be.achzak.civicgrant.core.common.domain.error.CommonErrorCode.GRANTED_AMOUNT_NOT_POSITIVE;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.FUNDING_CALL_ALREADY_CLOSED;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.FUNDING_CALL_ALREADY_OPEN;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.GRANT_EXCEEDS_REMAINING_BUDGET;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.common.domain.error.BusinessRuleViolationException;
import be.achzak.civicgrant.core.common.domain.error.ConflictException;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallCorrected;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallEvent;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallLaunched;
import be.achzak.civicgrant.core.fundingcall.domain.event.GrantCommitted;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class FundingCall {

    private final FundingCallId id;
    private final FundingCallReference reference;
    private FundingCallAnnouncement announcement;
    private SubmissionPeriod submissionPeriod;
    private BudgetEnvelope budget;
    private final long version;
    private final Instant createdAt;
    private final List<FundingCallEvent> events = new ArrayList<>();

    private FundingCall(
            FundingCallId id,
            FundingCallReference reference,
            FundingCallAnnouncement announcement,
            SubmissionPeriod submissionPeriod,
            BudgetEnvelope budget,
            long version,
            Instant createdAt) {
        this.id = id;
        this.reference = reference;
        this.announcement = announcement;
        this.submissionPeriod = submissionPeriod;
        this.budget = budget;
        this.version = version;
        this.createdAt = createdAt;
    }

    public static FundingCall launch(
            FundingCallReference reference,
            FundingCallAnnouncement announcement,
            SubmissionPeriod submissionPeriod,
            Money totalBudget,
            Money capPerApplication,
            Actor launchedBy,
            Instant now) {
        ensureStillCloses(submissionPeriod, now);
        BudgetEnvelope budget = BudgetEnvelope.unspent(totalBudget, capPerApplication);
        FundingCall fundingCall =
                new FundingCall(FundingCallId.generate(), reference, announcement, submissionPeriod, budget, 0, now);
        fundingCall.events.add(
                new FundingCallLaunched(fundingCall.id, fundingCall.reference, budget.total(), launchedBy.id(), now));
        return fundingCall;
    }

    public static FundingCall restore(
            FundingCallId id,
            FundingCallReference reference,
            FundingCallAnnouncement announcement,
            SubmissionPeriod submissionPeriod,
            BudgetEnvelope budget,
            long version,
            Instant createdAt) {
        return new FundingCall(id, reference, announcement, submissionPeriod, budget, version, createdAt);
    }

    public void correct(
            FundingCallAnnouncement newAnnouncement,
            SubmissionPeriod newSubmissionPeriod,
            Money newTotalBudget,
            Money newCapPerApplication,
            Actor correctedBy,
            Instant now) {
        if (!submissionPeriod.isUpcomingAt(now)) {
            throw new ConflictException(
                    FUNDING_CALL_ALREADY_OPEN,
                    "Funding call " + reference.value() + " opened at " + submissionPeriod.opensAt());
        }
        ensureStillCloses(newSubmissionPeriod, now);
        budget = BudgetEnvelope.unspent(newTotalBudget, newCapPerApplication);
        announcement = newAnnouncement;
        submissionPeriod = newSubmissionPeriod;
        events.add(new FundingCallCorrected(id, budget.total(), correctedBy.id(), now));
    }

    private static void ensureStillCloses(SubmissionPeriod submissionPeriod, Instant now) {
        if (submissionPeriod.isClosedAt(now)) {
            throw new BusinessRuleViolationException(
                    FUNDING_CALL_ALREADY_CLOSED, "A funding call closes in the future");
        }
    }

    public void commitGrant(Money amount, Actor decidedBy, Instant now) {
        if (!amount.isPositive()) {
            throw new BusinessRuleViolationException(
                    GRANTED_AMOUNT_NOT_POSITIVE, "A granted amount is greater than zero");
        }
        if (amount.isGreaterThan(budget.remaining())) {
            throw new BusinessRuleViolationException(
                    GRANT_EXCEEDS_REMAINING_BUDGET,
                    "Grant of " + amount.amount() + " exceeds the remaining budget of "
                            + budget.remaining().amount() + " in call " + reference.value());
        }
        budget = budget.commit(amount);
        events.add(new GrantCommitted(id, amount, decidedBy.id(), now));
    }

    public boolean isOpenAt(Instant moment) {
        return submissionPeriod.isOpenAt(moment);
    }

    public Money remainingBudget() {
        return budget.remaining();
    }

    public boolean isBudgetExhausted() {
        return !budget.remaining().isPositive();
    }

    public Money capPerApplication() {
        return budget.capPerApplication();
    }

    public List<FundingCallEvent> pullEvents() {
        List<FundingCallEvent> pulled = List.copyOf(events);
        events.clear();
        return pulled;
    }

    public FundingCallId id() {
        return id;
    }

    public FundingCallReference reference() {
        return reference;
    }

    public FundingCallAnnouncement announcement() {
        return announcement;
    }

    public LocalizedText title() {
        return announcement.title();
    }

    public LocalizedText purpose() {
        return announcement.purpose();
    }

    public List<EligibilityCondition> conditions() {
        return announcement.conditions();
    }

    public SubmissionPeriod submissionPeriod() {
        return submissionPeriod;
    }

    public BudgetEnvelope budget() {
        return budget;
    }

    public long version() {
        return version;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
