package com.coursework.stockkeeper.web.form;

import com.coursework.stockkeeper.entity.RoleName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class UserForm {

    @NotBlank(message = "Логін користувача є обов'язковим.")
    private String username;

    @NotBlank(message = "Пароль користувача є обов'язковим.")
    private String password;

    @NotBlank(message = "ПІБ користувача є обов'язковим.")
    private String fullName;

    @NotNull(message = "Роль користувача є обов'язковою.")
    private RoleName roleName;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public RoleName getRoleName() {
        return roleName;
    }

    public void setRoleName(RoleName roleName) {
        this.roleName = roleName;
    }
}
