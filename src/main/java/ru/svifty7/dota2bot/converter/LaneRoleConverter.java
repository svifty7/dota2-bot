package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.LaneRole;

@Converter(autoApply = true)
public class LaneRoleConverter implements AttributeConverter<LaneRole, String> {
    @Override
    public String convertToDatabaseColumn(LaneRole attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public LaneRole convertToEntityAttribute(String dbData) {
        return LaneRole.fromValue(dbData);
    }
}
