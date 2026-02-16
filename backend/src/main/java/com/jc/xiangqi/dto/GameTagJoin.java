package com.jc.xiangqi.dto;

import com.jc.xiangqi.entity.Tag;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameTagJoin {
    private Long gameId;
    private Tag tag;
}
