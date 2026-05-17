package com.coursework.stockkeeper.controller;

import com.coursework.stockkeeper.dto.CategoryRequest;
import com.coursework.stockkeeper.exception.InvalidOperationException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.service.CategoryService;
import com.coursework.stockkeeper.web.form.CategoryForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String listCategories(Model model) {
        model.addAttribute("categories", categoryService.getAllCategories());
        return "categories/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("categoryForm", new CategoryForm());
        model.addAttribute("createMode", true);
        return "categories/form";
    }

    @PostMapping("/create")
    public String createCategory(
            @Valid @ModelAttribute("categoryForm") CategoryForm categoryForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("createMode", true);
            return "categories/form";
        }

        try {
            categoryService.createCategory(new CategoryRequest(categoryForm.getName(), categoryForm.getDescription()));
            redirectAttributes.addFlashAttribute("successMessage", "Категорію збережено.");
            return "redirect:/categories";
        } catch (ServiceValidationException exception) {
            bindingResult.reject("categoryError", exception.getMessage());
            model.addAttribute("createMode", true);
            return "categories/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        var category = categoryService.getCategoryById(id);
        model.addAttribute("categoryForm", CategoryForm.fromCategory(category));
        model.addAttribute("categoryId", id);
        model.addAttribute("createMode", false);
        return "categories/form";
    }

    @PostMapping("/{id}/update")
    public String updateCategory(
            @PathVariable Long id,
            @Valid @ModelAttribute("categoryForm") CategoryForm categoryForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categoryId", id);
            model.addAttribute("createMode", false);
            return "categories/form";
        }

        try {
            categoryService.updateCategory(id, new CategoryRequest(categoryForm.getName(), categoryForm.getDescription()));
            redirectAttributes.addFlashAttribute("successMessage", "Категорію оновлено.");
            return "redirect:/categories";
        } catch (ServiceValidationException exception) {
            bindingResult.reject("categoryError", exception.getMessage());
            model.addAttribute("categoryId", id);
            model.addAttribute("createMode", false);
            return "categories/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("successMessage", "Категорію видалено.");
        } catch (InvalidOperationException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/categories";
    }
}
