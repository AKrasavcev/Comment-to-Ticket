package com.pulsedesk.dto;

import com.pulsedesk.model.Comment;
import com.pulsedesk.model.CommentSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /comments. {@code source} is optional and defaults to OTHER. */
public record CreateCommentRequest(
        @NotBlank @Size(max = Comment.MAX_TEXT_LENGTH) String text,
        CommentSource source) {
}
