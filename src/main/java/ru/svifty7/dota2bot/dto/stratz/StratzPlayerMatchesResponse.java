package ru.svifty7.dota2bot.dto.stratz;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StratzPlayerMatchesResponse {
    private StratzPlayerDto[] players;
}
