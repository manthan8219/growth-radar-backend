package com.growthradar.report.repository;

import com.growthradar.report.entity.Report;
import com.growthradar.report.enums.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReportRepository extends JpaRepository<Report, UUID> {

    Page<Report> findByCampaignId(UUID campaignId, Pageable pageable);

    List<Report> findByBusinessId(UUID businessId);

    List<Report> findByStatus(ReportStatus status);
}
