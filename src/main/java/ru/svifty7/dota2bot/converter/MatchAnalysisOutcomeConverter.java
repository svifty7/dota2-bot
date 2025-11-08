package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.MatchAnalysisOutcome;

@Converter(autoApply = true)
public class MatchAnalysisOutcomeConverter implements AttributeConverter<MatchAnalysisOutcome, String> {
    @Override
    public String convertToDatabaseColumn(MatchAnalysisOutcome attribute) {
        return attribute != null ? attribute.getKey() : null;
    }

    @Override
    public MatchAnalysisOutcome convertToEntityAttribute(String dbData) {
        return MatchAnalysisOutcome.fromValue(dbData);
    }
}
