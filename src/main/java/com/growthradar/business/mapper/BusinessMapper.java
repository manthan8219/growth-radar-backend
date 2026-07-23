package com.growthradar.business.mapper;

import com.growthradar.business.dto.BusinessResponse;
import com.growthradar.business.dto.BusinessSummary;
import com.growthradar.business.entity.Business;
import com.growthradar.configuration.MapperConfiguration;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface BusinessMapper {

    BusinessResponse toResponse(Business business);

    BusinessSummary toSummary(Business business);
}
