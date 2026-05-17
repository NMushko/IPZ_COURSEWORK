package com.coursework.stockkeeper.web.form;

import com.coursework.stockkeeper.entity.Category;
import jakarta.validation.constraints.NotBlank;

public class CategoryForm {

    @NotBlank(message = "Назва категорії є обов'язковою.")
    private String name;

    private String description;

    public static CategoryForm fromCategory(Category category) {
        CategoryForm form = new CategoryForm();
        form.setName(category.getName());
        form.setDescription(category.getDescription());
        return form;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
