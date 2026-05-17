package com.coursework.stockkeeper.controller;

import com.coursework.stockkeeper.service.CategoryService;
import com.coursework.stockkeeper.service.ComponentService;
import com.coursework.stockkeeper.service.ProductService;
import com.coursework.stockkeeper.service.UserAccountService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ComponentService componentService;
    private final UserAccountService userAccountService;

    public DashboardController(
            ProductService productService,
            CategoryService categoryService,
            ComponentService componentService,
            UserAccountService userAccountService
    ) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.componentService = componentService;
        this.userAccountService = userAccountService;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("productCount", productService.getAllProducts().size());
        model.addAttribute("categoryCount", categoryService.getAllCategories().size());
        model.addAttribute("componentCount", componentService.getAllComponents().size());
        model.addAttribute("userCount", userAccountService.getAllUsers().size());
        return "dashboard/index";
    }
}
