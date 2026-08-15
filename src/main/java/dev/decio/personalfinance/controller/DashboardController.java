package dev.decio.personalfinance.controller;

import dev.decio.personalfinance.model.User;
import dev.decio.personalfinance.service.CurrentUserService;
import dev.decio.personalfinance.service.MonthlyIncomeService;
import dev.decio.personalfinance.service.MonthlySummary;
import dev.decio.personalfinance.service.MonthlySummaryService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.YearMonth;

@Controller
public class DashboardController {

    private final MonthlySummaryService monthlySummaryService;
    private final MonthlyIncomeService monthlyIncomeService;
    private final CurrentUserService currentUserService;

    public DashboardController(
            MonthlySummaryService monthlySummaryService,
            MonthlyIncomeService monthlyIncomeService,
            CurrentUserService currentUserService) {
        this.monthlySummaryService = monthlySummaryService;
        this.monthlyIncomeService = monthlyIncomeService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/")
    public String dashboard(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) String month,
            Model model) {
        User user = currentUserService.resolve(principal);
        YearMonth targetMonth = parseMonth(month);
        MonthlySummary summary = monthlySummaryService.summarize(user, targetMonth);

        model.addAttribute("email", principal.getUsername());
        model.addAttribute("month", targetMonth);
        model.addAttribute("previousMonth", targetMonth.minusMonths(1));
        model.addAttribute("nextMonth", targetMonth.plusMonths(1));
        model.addAttribute("income", summary.income());
        model.addAttribute("totalSpending", summary.totalSpending());
        model.addAttribute("remaining", summary.remaining());
        model.addAttribute("categoryTotals", summary.spendingByCategory());
        return "dashboard";
    }

    @PostMapping("/income")
    public String setIncome(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam String month,
            @RequestParam BigDecimal amount,
            RedirectAttributes redirectAttributes) {
        User user = currentUserService.resolve(principal);
        YearMonth targetMonth = parseMonth(month);
        try {
            monthlyIncomeService.setIncome(user, targetMonth, amount);
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "Income must be a positive amount");
        }
        return "redirect:/?month=" + targetMonth;
    }

    private YearMonth parseMonth(String month) {
        return (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
    }
}
