package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.Lane;

@Converter(autoApply = true)
public class LaneConverter implements AttributeConverter<Lane, String> {
    @Override
    public String convertToDatabaseColumn(Lane attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public Lane convertToEntityAttribute(String dbData) {
        return Lane.fromValue(dbData);
    }
}
