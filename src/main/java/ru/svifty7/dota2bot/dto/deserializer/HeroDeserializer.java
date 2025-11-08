package ru.svifty7.dota2bot.dto.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import ru.svifty7.dota2bot.enums.Hero;

import java.io.IOException;

public class HeroDeserializer extends JsonDeserializer<Hero> {

    @Override
    public Hero deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        int heroId = parser.getValueAsInt();
        return Hero.fromValue(heroId);
    }
}
