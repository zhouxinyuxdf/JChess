package com.jc.xiangqi.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> items;
    private int page;
    private int limit;
    private long total;
    private int totalPages;
    
    public static <T> PageResponse<T> of(List<T> items, int page, int limit, long total) {
        return PageResponse.<T>builder()
                .items(items)
                .page(page)
                .limit(limit)
                .total(total)
                .totalPages((int) Math.ceil((double) total / limit))
                .build();
    }
}
