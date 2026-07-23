package com.growthradar.user.mapper;

import com.growthradar.configuration.MapperConfiguration;
import com.growthradar.user.domain.User;
import com.growthradar.user.dto.UserProfileResponse;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface UserMapper {

    UserProfileResponse toProfileResponse(User user);
}
