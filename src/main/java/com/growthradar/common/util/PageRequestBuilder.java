package com.growthradar.common.util;

import com.growthradar.common.constants.Constants;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public final class PageRequestBuilder {

    private PageRequestBuilder() {}

    public static PageRequest of(Integer page, Integer size) {
        int p = page != null ? Math.max(0, page) : Constants.DEFAULT_PAGE;
        int s = size != null ? Math.min(Math.max(1, size), Constants.MAX_PAGE_SIZE) : Constants.DEFAULT_PAGE_SIZE;
        return PageRequest.of(p, s);
    }

    public static PageRequest of(Integer page, Integer size, Sort sort) {
        int p = page != null ? Math.max(0, page) : Constants.DEFAULT_PAGE;
        int s = size != null ? Math.min(Math.max(1, size), Constants.MAX_PAGE_SIZE) : Constants.DEFAULT_PAGE_SIZE;
        return PageRequest.of(p, s, sort);
    }
}
