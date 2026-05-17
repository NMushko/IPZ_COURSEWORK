package com.coursework.stockkeeper.controller;

import com.coursework.stockkeeper.dto.UserCreateRequest;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.service.UserAccountService;
import com.coursework.stockkeeper.web.form.UserForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
public class UserController {

    private final UserAccountService userAccountService;

    public UserController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping
    public String listUsers(Model model) {
        model.addAttribute("users", userAccountService.getAllUsers());
        return "users/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("userForm", new UserForm());
        model.addAttribute("roles", userAccountService.getAvailableRoles());
        return "users/form";
    }

    @PostMapping("/create")
    public String createUser(
            @Valid @ModelAttribute("userForm") UserForm userForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", userAccountService.getAvailableRoles());
            return "users/form";
        }

        try {
            userAccountService.createUser(new UserCreateRequest(
                    userForm.getUsername(),
                    userForm.getPassword(),
                    userForm.getFullName(),
                    userForm.getRoleName()
            ));
            redirectAttributes.addFlashAttribute("successMessage", "Користувача збережено.");
            return "redirect:/users";
        } catch (ServiceValidationException exception) {
            bindingResult.reject("userError", exception.getMessage());
            model.addAttribute("roles", userAccountService.getAvailableRoles());
            return "users/form";
        }
    }
}
