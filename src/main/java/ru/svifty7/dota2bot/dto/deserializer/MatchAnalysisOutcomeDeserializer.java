package ru.svifty7.dota2bot.dto.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import ru.svifty7.dota2bot.enums.MatchAnalysisOutcome;

import java.io.IOException;

public class MatchAnalysisOutcomeDeserializer extends JsonDeserializer<MatchAnalysisOutcome> {

    @Override
    public MatchAnalysisOutcome deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        return MatchAnalysisOutcome.fromValue(value);
    }
}
