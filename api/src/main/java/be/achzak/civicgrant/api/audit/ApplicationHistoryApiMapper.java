package be.achzak.civicgrant.api.audit;

import static java.time.ZoneOffset.UTC;

import be.achzak.civicgrant.api.generated.model.HistoryEntryCollectionDto;
import be.achzak.civicgrant.api.generated.model.HistoryEntryDto;
import be.achzak.civicgrant.api.generated.model.HistoryStepDto;
import be.achzak.civicgrant.core.audit.application.port.in.HistoryEntry;
import be.achzak.civicgrant.core.audit.application.port.in.HistoryStep;
import java.util.List;

final class ApplicationHistoryApiMapper {

    private ApplicationHistoryApiMapper() {}

    static HistoryEntryCollectionDto toDto(List<HistoryEntry> history) {
        return new HistoryEntryCollectionDto(
                history.stream().map(ApplicationHistoryApiMapper::toDto).toList());
    }

    static HistoryStepDto toDto(HistoryStep step) {
        return HistoryStepDto.valueOf(step.name());
    }

    private static HistoryEntryDto toDto(HistoryEntry entry) {
        return new HistoryEntryDto(toDto(entry.step()), entry.occurredAt().atOffset(UTC));
    }
}
