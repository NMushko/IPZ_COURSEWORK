package com.coursework.stockkeeper.dto;

import com.coursework.stockkeeper.entity.RoleName;

public record UserCreateRequest(
        String username,
        String password,
        String fullName,
        RoleName roleName
) {
}
