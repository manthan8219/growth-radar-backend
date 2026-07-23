package com.growthradar.campaign.mapper;

import com.growthradar.campaign.domain.Campaign;
import com.growthradar.campaign.domain.CampaignCriteria;
import com.growthradar.campaign.dto.CampaignCriteriaDto;
import com.growthradar.campaign.dto.CampaignResponse;
import com.growthradar.campaign.dto.CampaignSummaryResponse;
import com.growthradar.configuration.MapperConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for the Campaign bounded context.
 *
 * <p><strong>Direction:</strong>
 * <ul>
 *   <li>{@link Campaign} → {@link CampaignResponse} (full detail response)</li>
 *   <li>{@link Campaign} → {@link CampaignSummaryResponse} (lightweight list response)</li>
 *   <li>{@link CampaignCriteria} → {@link CampaignCriteriaDto} (nested DTO)</li>
 * </ul>
 *
 * <p>Note: There is intentionally no {@code toEntity} mapping here. Campaign entities are
 * created exclusively via {@link Campaign#create} to preserve the rich domain model.
 * The service layer constructs the entity from the validated request.
 */
@Mapper(config = MapperConfiguration.class)
public interface CampaignMapper {

    /**
     * Maps a Campaign aggregate to a full CampaignResponse.
     * MapStruct will automatically use {@link #toCriteriaDto} for the nested criteria field.
     */
    CampaignResponse toResponse(Campaign campaign);

    /**
     * Maps a Campaign aggregate to a lightweight summary.
     * Flattens criteria fields (category, location) directly into the summary.
     */
    @Mapping(source = "criteria.category", target = "category")
    @Mapping(source = "criteria.location", target = "location")
    CampaignSummaryResponse toSummary(Campaign campaign);

    /**
     * Maps the {@link CampaignCriteria} value object to its DTO representation.
     * Used automatically by MapStruct when mapping nested {@code criteria} field.
     */
    CampaignCriteriaDto toCriteriaDto(CampaignCriteria criteria);
}
