package be.achzak.civicgrant.api.paging;

import be.achzak.civicgrant.core.common.application.paging.Page;
import java.net.URI;
import org.jspecify.annotations.Nullable;
import org.springframework.web.util.UriComponentsBuilder;

public record PageLinks(
        URI self, @Nullable URI next, @Nullable URI prev) {

    public static PageLinks of(Page<?> page, UriComponentsBuilder list) {
        boolean hasNext = (long) page.page() * page.pageSize() < page.total();
        boolean hasPrevious = page.page() > 1;
        return new PageLinks(
                linkTo(page.page(), page.pageSize(), list),
                hasNext ? linkTo(page.page() + 1, page.pageSize(), list) : null,
                hasPrevious ? linkTo(page.page() - 1, page.pageSize(), list) : null);
    }

    private static URI linkTo(int page, int pageSize, UriComponentsBuilder list) {
        return list.cloneBuilder()
                .queryParam("page", page)
                .queryParam("pageSize", pageSize)
                .build()
                .toUri();
    }
}
