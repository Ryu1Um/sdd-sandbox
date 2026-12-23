package com.example.sandbox.client;

import java.util.Optional;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface ClientMapper {

    ClientResponse toResponse(Client client);

    @Mapping(target = "id", ignore = true)
    Client toEntity(ClientRequest request);

    // Clients unaware of the country must not erase it, so a missing property keeps the current value
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "country", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(ClientRequest request, @MappingTarget Client client);

    default String unwrap(Optional<String> value) {
        return value == null ? null : value.orElse(null);
    }
}
