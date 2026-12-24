package be.achzak.civicgrant.core.common.application.paging;

import java.util.List;

public record Page<T>(List<T> items, int page, int pageSize, long total) {

    public Page {
        items = List.copyOf(items);
    }
}
