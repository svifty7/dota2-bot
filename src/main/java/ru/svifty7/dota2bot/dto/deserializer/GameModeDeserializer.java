package ru.svifty7.dota2bot.dto.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import ru.svifty7.dota2bot.enums.GameMode;

import java.io.IOException;

public class GameModeDeserializer extends JsonDeserializer<GameMode> {

    @Override
    public GameMode deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        return GameMode.fromValue(value);
    }
}
