package com.jc.xiangqi.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

@Data
public class GameRequest {
    
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;
    
    @Size(max = 100, message = "Red player name must not exceed 100 characters")
    private String redPlayer;
    
    @Size(max = 100, message = "Black player name must not exceed 100 characters")
    private String blackPlayer;
    
    @Size(max = 200, message = "Event name must not exceed 200 characters")
    private String event;
    
    private LocalDate gameDate;
    
    @Size(max = 20, message = "Result must not exceed 20 characters")
    private String result;
    
    private String comment;
    
    @NotBlank(message = "Game data is required")
    private String gameData; // JSON string containing move tree
    
    private Boolean isPublic;
    
    private List<Long> tagIds;
}
