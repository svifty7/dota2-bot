package ru.svifty7.dota2bot.dto.stratz;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StratzPlayerDto {
    private Long steamAccountId;

    private List<StratzMatchDto> matches;
}
