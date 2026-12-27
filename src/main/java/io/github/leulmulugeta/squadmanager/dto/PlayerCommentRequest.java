package io.github.leulmulugeta.squadmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PlayerCommentRequest {

    @NotBlank(message = "Le contenu du commentaire est obligatoire.")
    @Size(max = 500, message = "Le commentaire ne peut pas dépasser 500 caractères.")
    private String content;

    public void setContent(String content) {
        this.content = content == null ? null : content.strip();
    }
}
