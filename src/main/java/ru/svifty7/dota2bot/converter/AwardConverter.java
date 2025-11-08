package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.Award;

@Converter(autoApply = true)
public class AwardConverter implements AttributeConverter<Award, String> {
    @Override
    public String convertToDatabaseColumn(Award attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public Award convertToEntityAttribute(String dbData) {
        return Award.fromValue(dbData);
    }
}
