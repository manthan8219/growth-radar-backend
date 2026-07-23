package com.growthradar.audit;

import com.growthradar.business.entity.Business;

public interface AuditService {

    /**
     * Probes the business website and extracts available signals.
     * Never throws — all errors are captured in the returned {@link AuditResult}.
     */
    AuditResult audit(Business business);
}
