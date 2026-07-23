package com.growthradar.report.exception;

import com.growthradar.common.exception.ResourceNotFoundException;

import java.util.UUID;

public class ReportNotFoundException extends ResourceNotFoundException {

    public ReportNotFoundException(UUID id) {
        super("Report", id);
    }
}
