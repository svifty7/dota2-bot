package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.LaneOutcome;

@Converter(autoApply = true)
public class LaneOutcomeConverter implements AttributeConverter<LaneOutcome, String> {
    @Override
    public String convertToDatabaseColumn(LaneOutcome attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public LaneOutcome convertToEntityAttribute(String dbData) {
        return LaneOutcome.fromValue(dbData);
    }
}
