package com.growthradar.outreach.exception;

import com.growthradar.common.exception.ResourceNotFoundException;

import java.util.UUID;

public class OutreachNotFoundException extends ResourceNotFoundException {

    public OutreachNotFoundException(UUID id) {
        super("Outreach", id);
    }
}
