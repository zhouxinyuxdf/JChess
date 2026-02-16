package com.jc.xiangqi.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Favorite {
    private Long id;
    private Long userId;
    private Long gameId;
    private LocalDateTime createdAt;
    
    // Transient field
    private Game game;
}
