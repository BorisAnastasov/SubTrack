package com.subtrack.controller;

import com.subtrack.constant.ApiConstants;
import com.subtrack.dto.response.TipResponse;
import com.subtrack.service.TipsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('USER') and !hasAuthority('ADMIN')")
public class TipsController {

    private final TipsService tipsService;

    @GetMapping(ApiConstants.TIPS)
    public ResponseEntity<List<TipResponse>> getTips() {
        return ResponseEntity.ok(tipsService.getTips());
    }
}
