package com.staylo.dto;

/**
 * Photo metadata referencing a Google Places photo via Staylo's backend proxy URL.
 */
public record PhotoDto(
        String name,
        Integer widthPx,
        Integer heightPx,
        String proxyUrl,
        String attribution
) {
}
