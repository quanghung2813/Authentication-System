package com.example.authentication_system.mapper;

import com.example.authentication_system.dto.request.RegisterRequest;
import com.example.authentication_system.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;

@Mapper(componentModel = "spring")
public interface UserMapper {
    User toUser(RegisterRequest request);
}
