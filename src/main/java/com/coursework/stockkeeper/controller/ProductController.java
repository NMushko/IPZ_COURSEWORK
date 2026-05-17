package com.coursework.stockkeeper.controller;

import com.coursework.stockkeeper.dto.ProductComponentRequest;
import com.coursework.stockkeeper.dto.ProductImageRequest;
import com.coursework.stockkeeper.dto.ProductRequest;
import com.coursework.stockkeeper.entity.Product;
import com.coursework.stockkeeper.exception.DuplicateProductCodeException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.service.CategoryService;
import com.coursework.stockkeeper.service.ComponentService;
import com.coursework.stockkeeper.service.ProductService;
import com.coursework.stockkeeper.web.form.ProductForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ComponentService componentService;

    public ProductController(
            ProductService productService,
            CategoryService categoryService,
            ComponentService componentService
    ) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.componentService = componentService;
    }

    @GetMapping
    public String listProducts(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long componentId,
            Model model
    ) {
        model.addAttribute("products", productService.searchProducts(query, categoryId, componentId));
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("components", componentService.getAllComponents());
        model.addAttribute("query", query);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("componentId", componentId);
        return "products/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        prepareProductForm(model, new ProductForm(), true);
        return "products/form";
    }

    @PostMapping("/create")
    public String createProduct(
            @Valid @ModelAttribute("productForm") ProductForm productForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            prepareProductForm(model, productForm, true);
            return "products/form";
        }

        try {
            productService.createProduct(toRequest(productForm));
            redirectAttributes.addFlashAttribute("successMessage", "Товар збережено.");
            return "redirect:/products";
        } catch (DuplicateProductCodeException exception) {
            bindingResult.rejectValue("code", "duplicate", exception.getMessage());
        } catch (ServiceValidationException exception) {
            bindingResult.reject("productError", exception.getMessage());
        }

        prepareProductForm(model, productForm, true);
        return "products/form";
    }

    @GetMapping("/{id}")
    public String showProductDetails(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.getProductById(id));
        return "products/details";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        Product product = productService.getProductById(id);
        ProductForm productForm = ProductForm.fromProduct(product);
        prepareProductForm(model, productForm, false);
        model.addAttribute("productId", id);
        return "products/form";
    }

    @PostMapping("/{id}/update")
    public String updateProduct(
            @PathVariable Long id,
            @Valid @ModelAttribute("productForm") ProductForm productForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            prepareProductForm(model, productForm, false);
            model.addAttribute("productId", id);
            return "products/form";
        }

        try {
            productService.updateProduct(id, toRequest(productForm));
            redirectAttributes.addFlashAttribute("successMessage", "Товар оновлено.");
            return "redirect:/products/" + id;
        } catch (DuplicateProductCodeException exception) {
            bindingResult.rejectValue("code", "duplicate", exception.getMessage());
        } catch (ServiceValidationException exception) {
            bindingResult.reject("productError", exception.getMessage());
        }

        prepareProductForm(model, productForm, false);
        model.addAttribute("productId", id);
        return "products/form";
    }

    @PostMapping("/{id}/delete")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        productService.deleteProduct(id);
        redirectAttributes.addFlashAttribute("successMessage", "Товар видалено.");
        return "redirect:/products";
    }

    private void prepareProductForm(Model model, ProductForm productForm, boolean createMode) {
        model.addAttribute("productForm", productForm);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("components", componentService.getAllComponents());
        model.addAttribute("createMode", createMode);
    }

    private ProductRequest toRequest(ProductForm productForm) {
        List<ProductComponentRequest> componentRequests = new ArrayList<>();
        if (productForm.getComponentIds() != null) {
            productForm.getComponentIds().stream()
                    .sorted(Comparator.naturalOrder())
                    .forEach(componentId -> componentRequests.add(
                            new ProductComponentRequest(componentId, BigDecimal.ONE, null)
                    ));
        }

        List<ProductImageRequest> imageRequests = new ArrayList<>();
        if (productForm.getImagePath() != null && !productForm.getImagePath().trim().isEmpty()) {
            String normalizedPath = productForm.getImagePath().trim();
            String fileName = extractFileName(normalizedPath);
            imageRequests.add(new ProductImageRequest(fileName, fileName, null, normalizedPath, true));
        }

        return new ProductRequest(
                productForm.getName(),
                productForm.getCode(),
                productForm.getDescription(),
                productForm.getPrice(),
                productForm.getCategoryId(),
                componentRequests,
                imageRequests
        );
    }

    private String extractFileName(String path) {
        int slashIndex = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return slashIndex >= 0 ? path.substring(slashIndex + 1) : path;
    }
}
