package com.coursework.stockkeeper.web.form;

import com.coursework.stockkeeper.entity.Component;
import jakarta.validation.constraints.NotBlank;

public class ComponentForm {

    @NotBlank(message = "Назва компонента є обов'язковою.")
    private String name;

    private String description;

    public static ComponentForm fromComponent(Component component) {
        ComponentForm form = new ComponentForm();
        form.setName(component.getName());
        form.setDescription(component.getDescription());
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
