package ru.svifty7.dota2bot.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import ru.svifty7.dota2bot.enums.Hero;

@Converter(autoApply = true)
public class HeroConverter implements AttributeConverter<Hero, Integer> {
    @Override
    public Integer convertToDatabaseColumn(Hero attribute) {
        return attribute != null ? attribute.getId() : null;
    }

    @Override
    public Hero convertToEntityAttribute(Integer dbData) {
        if (dbData == null) return null;
        return Hero.fromValue(dbData);
    }
}
