package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.Position;

@Converter(autoApply = true)
public class PositionConverter implements AttributeConverter<Position, String> {
    @Override
    public String convertToDatabaseColumn(Position attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public Position convertToEntityAttribute(String dbData) {
        return Position.fromValue(dbData);
    }
}
