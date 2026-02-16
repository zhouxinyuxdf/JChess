package com.jc.xiangqi.dto;

import com.jc.xiangqi.entity.Tag;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameDto {
    private Long id;
    private Long userId;
    private String username;
    private String title;
    private String redPlayer;
    private String blackPlayer;
    private String event;
    private LocalDate gameDate;
    private String result;
    private String comment;
    private String gameData;
    private Boolean isPublic;
    private Integer viewCount;
    private List<Tag> tags;
    private Boolean isFavorite;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
