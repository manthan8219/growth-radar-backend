package com.growthradar.configuration;

/**
 * MapStruct shared mapper configuration.
 * All mappers reference this via @Mapper(config = MapperConfiguration.class).
 */
@org.mapstruct.MapperConfig(
        componentModel = "spring",
        unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE
)
public interface MapperConfiguration {
}
