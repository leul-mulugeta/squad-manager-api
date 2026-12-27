package io.github.leulmulugeta.squadmanager.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
@JsonPropertyOrder({
        "commentId", "content", "createdAt", "updatedAt"
})
public class PlayerCommentResponse {

    private Integer commentId;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
