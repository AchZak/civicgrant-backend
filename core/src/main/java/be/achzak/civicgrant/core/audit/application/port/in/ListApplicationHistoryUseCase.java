package be.achzak.civicgrant.core.audit.application.port.in;

import java.util.List;

public interface ListApplicationHistoryUseCase {

    List<HistoryEntry> list(ListApplicationHistoryQuery query);
}
