package dev.decio.personalfinance.controller;

import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.service.CategoryInUseException;
import dev.decio.personalfinance.service.CategoryNotFoundException;
import dev.decio.personalfinance.service.CategoryService;
import dev.decio.personalfinance.service.CurrentUserService;
import dev.decio.personalfinance.service.DuplicateCategoryNameException;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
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
    private final CurrentUserService currentUserService;

    public CategoryController(CategoryService categoryService, CurrentUserService currentUserService) {
        this.categoryService = categoryService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = currentUserService.resolve(principal);
        model.addAttribute("categories", categoryService.listForUser(user));
        if (!model.containsAttribute("categoryForm")) {
            model.addAttribute("categoryForm", new CategoryForm(""));
        }
        return "categories";
    }

    @PostMapping
    public String create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @ModelAttribute("categoryForm") CategoryForm form,
            BindingResult bindingResult,
            Model model) {
        User user = currentUserService.resolve(principal);

        if (!bindingResult.hasErrors()) {
            try {
                categoryService.create(user, form.name());
                return "redirect:/categories";
            } catch (DuplicateCategoryNameException e) {
                bindingResult.rejectValue("name", "name.duplicate", "This category already exists");
            }
        }

        model.addAttribute("categories", categoryService.listForUser(user));
        return "categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        User user = currentUserService.resolve(principal);
        try {
            categoryService.delete(user, id);
        } catch (CategoryNotFoundException e) {
            // Not owned by this user (or doesn't exist) - nothing to reveal, just redirect back.
        } catch (CategoryInUseException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/categories";
    }
}
