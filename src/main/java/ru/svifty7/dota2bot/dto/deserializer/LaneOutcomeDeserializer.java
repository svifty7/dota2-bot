package ru.svifty7.dota2bot.dto.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import ru.svifty7.dota2bot.enums.LaneOutcome;

import java.io.IOException;

public class LaneOutcomeDeserializer extends JsonDeserializer<LaneOutcome> {

    @Override
    public LaneOutcome deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        return LaneOutcome.fromValue(value);
    }
}
