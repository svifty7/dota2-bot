package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.GameMode;

@Converter(autoApply = true)
public class GameModeConverter implements AttributeConverter<GameMode, String> {
    @Override
    public String convertToDatabaseColumn(GameMode attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public GameMode convertToEntityAttribute(String dbData) {
        return GameMode.fromValue(dbData);
    }
}
