package com.zjgsu.scy.boardgame.dto;

import jakarta.validation.constraints.*;

public class BoardgameDtos {
    public record Create(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 100) String category,
        @Min(1) @Max(10000) int quantity
    ) {}
}
