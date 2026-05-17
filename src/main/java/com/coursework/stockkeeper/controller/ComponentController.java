package com.coursework.stockkeeper.controller;

import com.coursework.stockkeeper.dto.ComponentRequest;
import com.coursework.stockkeeper.exception.InvalidOperationException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.service.ComponentService;
import com.coursework.stockkeeper.web.form.ComponentForm;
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
@RequestMapping("/components")
public class ComponentController {

    private final ComponentService componentService;

    public ComponentController(ComponentService componentService) {
        this.componentService = componentService;
    }

    @GetMapping
    public String listComponents(Model model) {
        model.addAttribute("components", componentService.getAllComponents());
        return "components/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("componentForm", new ComponentForm());
        model.addAttribute("createMode", true);
        return "components/form";
    }

    @PostMapping("/create")
    public String createComponent(
            @Valid @ModelAttribute("componentForm") ComponentForm componentForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("createMode", true);
            return "components/form";
        }

        try {
            componentService.createComponent(new ComponentRequest(componentForm.getName(), componentForm.getDescription()));
            redirectAttributes.addFlashAttribute("successMessage", "Компонент збережено.");
            return "redirect:/components";
        } catch (ServiceValidationException exception) {
            bindingResult.reject("componentError", exception.getMessage());
            model.addAttribute("createMode", true);
            return "components/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        var component = componentService.getComponentById(id);
        model.addAttribute("componentForm", ComponentForm.fromComponent(component));
        model.addAttribute("componentId", id);
        model.addAttribute("createMode", false);
        return "components/form";
    }

    @PostMapping("/{id}/update")
    public String updateComponent(
            @PathVariable Long id,
            @Valid @ModelAttribute("componentForm") ComponentForm componentForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("componentId", id);
            model.addAttribute("createMode", false);
            return "components/form";
        }

        try {
            componentService.updateComponent(id, new ComponentRequest(componentForm.getName(), componentForm.getDescription()));
            redirectAttributes.addFlashAttribute("successMessage", "Компонент оновлено.");
            return "redirect:/components";
        } catch (ServiceValidationException exception) {
            bindingResult.reject("componentError", exception.getMessage());
            model.addAttribute("componentId", id);
            model.addAttribute("createMode", false);
            return "components/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteComponent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            componentService.deleteComponent(id);
            redirectAttributes.addFlashAttribute("successMessage", "Компонент видалено.");
        } catch (InvalidOperationException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/components";
    }
}
