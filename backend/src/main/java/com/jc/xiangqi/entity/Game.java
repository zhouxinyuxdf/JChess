package com.jc.xiangqi.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Game {
    private Long id;
    private Long userId;
    private String title;
    private String redPlayer;
    private String blackPlayer;
    private String event;
    private LocalDate gameDate;
    private String result;
    private String comment;
    private String gameData; // JSON string
    private Boolean isPublic;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Transient fields for joined data
    private List<Tag> tags;
    private Boolean isFavorite;
    private String username; // Owner's username
}
