package com.example.wms.controller;

import com.example.wms.service.SystemResourceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SystemResourceController {
    private final SystemResourceService resources;

    @GetMapping(SystemResourceService.PREFIX + "{name:logo|favicon}/{version}")
    public ResponseEntity<byte[]> image(@PathVariable String name, @PathVariable UUID version) {
        return resources.find(SystemResourceService.PREFIX + name + "/" + version)
                .map(image -> ResponseEntity.ok()
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                        .header("X-Content-Type-Options", "nosniff")
                        .header("Content-Disposition", "inline")
                        .contentType(MediaType.parseMediaType(image.type()))
                        .body(image.bytes()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
