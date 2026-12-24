package com.project.movie_reservation_system.dto;

import lombok.Builder;
import lombok.Data;
import org.springframework.data.domain.Page;

import java.util.List;

@Data
@Builder
public class PagedApiResponseDto {
    int totalPages;
    long totalElements;
    List<?> currentPageData;
    int currentCount;

    public static PagedApiResponseDto from(Page<?> page) {
        return PagedApiResponseDto.builder()
                .totalPages(page.getTotalPages())
                .totalElements(page.getTotalElements())
                .currentPageData(page.getContent())
                .currentCount(page.getNumberOfElements())
                .build();
    }
}
