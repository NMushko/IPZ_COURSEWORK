package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.UserCreateRequest;
import com.coursework.stockkeeper.entity.Role;
import com.coursework.stockkeeper.entity.RoleName;
import com.coursework.stockkeeper.entity.UserAccount;
import com.coursework.stockkeeper.exception.EntityNotFoundException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.repository.RoleRepository;
import com.coursework.stockkeeper.repository.UserAccountRepository;
import com.coursework.stockkeeper.service.UserAccountService;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class UserAccountServiceImpl implements UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAccountServiceImpl(
            UserAccountRepository userAccountRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userAccountRepository = userAccountRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserAccount getUserById(Long userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Користувача не знайдено."));
    }

    @Override
    @Transactional(readOnly = true)
    public UserAccount getUserByUsername(String username) {
        return userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Користувача не знайдено."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserAccount> getAllUsers() {
        return userAccountRepository.findAll(Sort.by(Sort.Direction.ASC, "username"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleName> getAvailableRoles() {
        return Arrays.asList(RoleName.values());
    }

    @Override
    public UserAccount createUser(UserCreateRequest request) {
        validateRequest(request);

        Role role = roleRepository.findByName(request.roleName())
                .orElseThrow(() -> new EntityNotFoundException("Роль не знайдено."));

        UserAccount userAccount = new UserAccount();
        userAccount.setUsername(request.username().trim());
        userAccount.setPassword(passwordEncoder.encode(request.password().trim()));
        userAccount.setFullName(request.fullName().trim());
        userAccount.setEnabled(true);
        userAccount.setRoles(Set.of(role));

        return userAccountRepository.save(userAccount);
    }

    private void validateRequest(UserCreateRequest request) {
        if (request == null) {
            throw new ServiceValidationException("Дані користувача відсутні.");
        }

        if (request.roleName() == null) {
            throw new ServiceValidationException("Роль користувача є обов'язковою.");
        }

        if (request.username() == null || request.username().trim().isEmpty()) {
            throw new ServiceValidationException("Логін користувача є обов'язковим.");
        }

        if (request.fullName() == null || request.fullName().trim().isEmpty()) {
            throw new ServiceValidationException("ПІБ користувача є обов'язковим.");
        }

        if (request.password() == null || request.password().trim().isEmpty()) {
            throw new ServiceValidationException("Пароль користувача є обов'язковим.");
        }

        if (userAccountRepository.existsByUsername(request.username().trim())) {
            throw new ServiceValidationException("Логін користувача вже використовується.");
        }
    }
}
