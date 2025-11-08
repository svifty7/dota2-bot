package ru.svifty7.dota2bot.dto.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import ru.svifty7.dota2bot.enums.Award;

import java.io.IOException;

public class AwardDeserializer extends JsonDeserializer<Award> {

    @Override
    public Award deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        return Award.fromValue(value);
    }
}
