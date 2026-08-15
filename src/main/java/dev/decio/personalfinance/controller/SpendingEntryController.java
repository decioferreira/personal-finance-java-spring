package dev.decio.personalfinance.controller;

import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.service.CategoryNotFoundException;
import dev.decio.personalfinance.service.CategoryService;
import dev.decio.personalfinance.service.CurrentUserService;
import dev.decio.personalfinance.service.SpendingEntryNotFoundException;
import dev.decio.personalfinance.service.SpendingEntryService;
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

@Controller
@RequestMapping("/spending")
public class SpendingEntryController {

    private final SpendingEntryService spendingEntryService;
    private final CategoryService categoryService;
    private final CurrentUserService currentUserService;

    public SpendingEntryController(
            SpendingEntryService spendingEntryService,
            CategoryService categoryService,
            CurrentUserService currentUserService) {
        this.spendingEntryService = spendingEntryService;
        this.categoryService = categoryService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = currentUserService.resolve(principal);
        model.addAttribute("entries", spendingEntryService.listForUser(user));
        model.addAttribute("categories", categoryService.listForUser(user));
        if (!model.containsAttribute("spendingEntryForm")) {
            model.addAttribute("spendingEntryForm", new SpendingEntryForm(null, null, "", null));
        }
        return "spending";
    }

    @PostMapping
    public String create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @ModelAttribute("spendingEntryForm") SpendingEntryForm form,
            BindingResult bindingResult,
            Model model) {
        User user = currentUserService.resolve(principal);

        if (!bindingResult.hasErrors()) {
            try {
                spendingEntryService.create(
                        user, form.date(), form.amount(), form.description(), form.categoryId());
                return "redirect:/spending";
            } catch (CategoryNotFoundException e) {
                bindingResult.rejectValue("categoryId", "categoryId.invalid", "Invalid category");
            }
        }

        model.addAttribute("entries", spendingEntryService.listForUser(user));
        model.addAttribute("categories", categoryService.listForUser(user));
        return "spending";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @AuthenticationPrincipal UserDetails principal, @PathVariable Long id, Model model) {
        User user = currentUserService.resolve(principal);
        var entry = spendingEntryService.get(user, id);
        model.addAttribute("entryId", id);
        model.addAttribute("spendingEntryForm", new SpendingEntryForm(
                entry.getDate(), entry.getAmount(), entry.getDescription(), entry.getCategory().getId()));
        model.addAttribute("categories", categoryService.listForUser(user));
        return "spending-edit";
    }

    @PostMapping("/{id}")
    public String update(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id,
            @Valid @ModelAttribute("spendingEntryForm") SpendingEntryForm form,
            BindingResult bindingResult,
            Model model) {
        User user = currentUserService.resolve(principal);

        if (!bindingResult.hasErrors()) {
            try {
                spendingEntryService.update(
                        user, id, form.date(), form.amount(), form.description(), form.categoryId());
                return "redirect:/spending";
            } catch (SpendingEntryNotFoundException e) {
                return "redirect:/spending";
            } catch (CategoryNotFoundException e) {
                bindingResult.rejectValue("categoryId", "categoryId.invalid", "Invalid category");
            }
        }

        model.addAttribute("entryId", id);
        model.addAttribute("categories", categoryService.listForUser(user));
        return "spending-edit";
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        User user = currentUserService.resolve(principal);
        try {
            spendingEntryService.delete(user, id);
        } catch (SpendingEntryNotFoundException e) {
            // Not owned by this user (or doesn't exist) - nothing to reveal, just redirect back.
        }
        return "redirect:/spending";
    }
}
