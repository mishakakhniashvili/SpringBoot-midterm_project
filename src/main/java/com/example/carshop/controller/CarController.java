package com.example.carshop.controller;

import com.example.carshop.dto.CarCreateRequest;
import com.example.carshop.dto.CarRequest;
import com.example.carshop.dto.CarResponse;
import com.example.carshop.dto.PhotoPayload;
import com.example.carshop.service.CarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;

import static com.example.carshop.config.OpenApiConfig.BASIC_AUTH;

@RestController
@RequestMapping(value = "/api/cars", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class CarController {
    private final CarService service;

    @GetMapping
    @Operation(summary = "Search and filter inventory")
    public Page<CarResponse> list(@RequestParam(defaultValue = "") String keyword,
                                  @RequestParam(required = false) Long manufacturerId,
                                  @RequestParam(required = false) Long dealershipId,
                                  @RequestParam(required = false) Long featureId,
                                  @RequestParam(required = false) BigDecimal minPrice,
                                  @RequestParam(required = false) BigDecimal maxPrice,
                                  @ParameterObject Pageable pageable) {
        return service.list(keyword, manufacturerId, dealershipId, featureId, minPrice, maxPrice,
            PageRequests.checked(pageable, "id", "model", "modelYear", "price", "vin"));
    }

    @GetMapping("/{id}")
    public CarResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = BASIC_AUTH)
    public ResponseEntity<CarResponse> create(@Valid @RequestBody CarCreateRequest request) {
        var result = service.create(request, request.getPhoto());
        return ResponseEntity.created(URI.create("/api/cars/" + result.id())).body(result);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = BASIC_AUTH)
    public CarResponse update(@PathVariable Long id, @Valid @RequestBody CarRequest request) {
        return service.update(id, request);
    }

    @PutMapping(value = "/{id}/photo", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Replace a car's photo")
    @SecurityRequirement(name = BASIC_AUTH)
    public CarResponse replacePhoto(@PathVariable Long id, @Valid @RequestBody PhotoPayload photo) {
        return service.updatePhoto(id, photo);
    }

    @GetMapping("/{id}/photo")
    @Operation(summary = "Get a car's photo as Base64-encoded JSON")
    public PhotoPayload getPhoto(@PathVariable Long id) {
        return service.photo(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = BASIC_AUTH)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
