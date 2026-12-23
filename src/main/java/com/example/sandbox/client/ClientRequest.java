package com.example.sandbox.client;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Optional;
import tools.jackson.databind.annotation.JsonDeserialize;

public record ClientRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Email @Size(max = 255) String email,
        @Size(max = 32) String phone,
        // null: absent from the request, empty: explicit null
        @JsonDeserialize(using = PresenceAwareStringDeserializer.class) Optional<@CountryCode String> country
) {
}
