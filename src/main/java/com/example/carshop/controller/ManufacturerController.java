package com.example.carshop.controller;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springdoc.core.annotations.ParameterObject;
import com.example.carshop.dto.*;
import com.example.carshop.service.ManufacturerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.net.URI;

import static com.example.carshop.config.OpenApiConfig.BASIC_AUTH;

@RestController
@RequestMapping(value = "/api/manufacturers", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class   ManufacturerController {
    private final ManufacturerService service;
    @GetMapping
    public Page<ReferenceResponse> list(@RequestParam(defaultValue = "") String name, @ParameterObject Pageable pageable) {
        return service.list(name, PageRequests.checked(pageable, "id", "name"));
    }
    @GetMapping("/{id}")
    public ReferenceResponse get(@PathVariable Long id) { return service.get(id); }
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = BASIC_AUTH)
    public ResponseEntity<ReferenceResponse> create(@Valid @RequestBody ReferenceRequest request) {
        var result = service.create(request);
        return ResponseEntity.created(URI.create("/api/manufacturers/" + result.id())).body(result);
    }
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = BASIC_AUTH)
    public ReferenceResponse update(@PathVariable Long id, @Valid @RequestBody ReferenceRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = BASIC_AUTH)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
