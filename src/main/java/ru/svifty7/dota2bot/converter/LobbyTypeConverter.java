package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.LobbyType;

@Converter(autoApply = true)
public class LobbyTypeConverter implements AttributeConverter<LobbyType, String> {
    @Override
    public String convertToDatabaseColumn(LobbyType attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public LobbyType convertToEntityAttribute(String dbData) {
        return LobbyType.fromValue(dbData);
    }
}
