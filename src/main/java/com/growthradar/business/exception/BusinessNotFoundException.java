package com.growthradar.business.exception;

import com.growthradar.common.exception.ResourceNotFoundException;

import java.util.UUID;

public class BusinessNotFoundException extends ResourceNotFoundException {

    public BusinessNotFoundException(UUID id) {
        super("Business", id);
    }
}
