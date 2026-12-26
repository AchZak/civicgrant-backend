package be.achzak.civicgrant.api.grantapplication;

import be.achzak.civicgrant.api.generated.model.ApplicationSortDto;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

// Spring matches an enum parameter by its constant's name, and -updatedAt can't be one.
@Component
class ApplicationSortConverter implements Converter<String, ApplicationSortDto> {

    @Override
    public ApplicationSortDto convert(String sort) {
        return ApplicationSortDto.fromValue(sort);
    }
}
