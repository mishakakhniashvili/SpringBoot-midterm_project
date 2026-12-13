package com.example.carshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record PhotoPayload(
    @NotBlank @Schema(allowableValues = {"image/jpeg", "image/png"}) String contentType,
    @NotEmpty @Size(max = MAX_BYTES, message = "must be at most 5 MB after decoding")
    @Schema(type = "string", format = "byte", description = "Base64-encoded JPEG or PNG") byte[] data
) {
    public static final int MAX_BYTES = 5 * 1024 * 1024;
}
