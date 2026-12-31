package com.subtrack.service;

import com.subtrack.dto.response.TipResponse;

import java.util.List;

public interface TipsService {
    List<TipResponse> getTips();
}
