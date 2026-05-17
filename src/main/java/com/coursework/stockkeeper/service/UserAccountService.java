package com.coursework.stockkeeper.service;

import com.coursework.stockkeeper.dto.UserCreateRequest;
import com.coursework.stockkeeper.entity.RoleName;
import com.coursework.stockkeeper.entity.UserAccount;

import java.util.List;

public interface UserAccountService {

    UserAccount getUserById(Long userId);

    UserAccount getUserByUsername(String username);

    List<UserAccount> getAllUsers();

    List<RoleName> getAvailableRoles();

    UserAccount createUser(UserCreateRequest request);
}
