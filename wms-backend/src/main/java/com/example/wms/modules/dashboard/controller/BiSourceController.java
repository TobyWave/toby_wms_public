package com.example.wms.modules.dashboard.controller;

import com.example.wms.common.Result;
import com.example.wms.modules.dashboard.dto.BiDataResponse;
import com.example.wms.modules.dashboard.dto.BiSourceRequest;
import com.example.wms.modules.dashboard.service.impl.BiSourceService;
import com.example.wms.security.AuthExpressions;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dashboard/sources")
@PreAuthorize(AuthExpressions.HOMEPAGE_CONFIG)
public class BiSourceController {
    private final BiSourceService service;

    @GetMapping
    public Result<List<BiSourceService.SourceResponse>> list() {
        return Result.success(service.list());
    }

    @PostMapping("/test")
    public Result<BiDataResponse> test(@RequestBody @Valid BiSourceRequest request) {
        return Result.success(service.test(request));
    }

    @PostMapping
    public Result<String> create(@RequestBody @Valid BiSourceRequest request) {
        return Result.success(service.save(null, request));
    }

    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody @Valid BiSourceRequest request) {
        return Result.success(service.save(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.success();
    }

    @GetMapping("/{id}/data")
    @PreAuthorize("isAuthenticated()")
    public Result<BiDataResponse> data(@PathVariable Long id) {
        return Result.success(service.data(id));
    }
}
