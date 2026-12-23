package com.example.sandbox.client;

import java.util.Optional;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Tells a missing property ({@code null}) from an explicit JSON null ({@code Optional.empty()}).
 * By default Jackson maps both to {@code Optional.empty()}.
 */
class PresenceAwareStringDeserializer extends ValueDeserializer<Optional<String>> {

    @Override
    public Optional<String> deserialize(JsonParser parser, DeserializationContext context) {
        return Optional.of(context.readValue(parser, String.class));
    }

    @Override
    public Object getNullValue(DeserializationContext context) {
        return Optional.empty();
    }

    @Override
    public Object getAbsentValue(DeserializationContext context) {
        return null;
    }
}
