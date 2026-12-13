package com.example.carshop.dto;

import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CarCreateRequest extends CarRequest {
    @Valid
    private PhotoPayload photo;
}
