package ru.svifty7.dota2bot.dto.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.time.Instant;

public class UnixTimestampDeserializer extends JsonDeserializer<Instant> {

    @Override
    public Instant deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        JsonToken token = parser.currentToken();

        // Обработка null
        if (token == JsonToken.VALUE_NULL) {
            return null;
        }

            if (!token.isNumeric()) {
                return null;
            }

        try {
            long timestamp = parser.getLongValue();

            if (timestamp < 0) {
                return null;
            }

            return Instant.ofEpochSecond(timestamp);
        } catch (Exception e) {
            return null;
        }
    }
}
