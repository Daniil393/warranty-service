package com.warranty.api_gateway.web;

import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.ClaimService;
import com.warranty.api_gateway.service.ProductService;
import com.warranty.api_gateway.service.AccessService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.warranty.api_gateway.service.ClaimQueue;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Controller
public class DashboardController {
    private final ClaimService claimService;
    private final ProductService productService;
    private final AccessService accessService;
    private final ClaimQueue queue;
    private final com.warranty.api_gateway.service.UserService users;
    private final com.warranty.support.service.AuditService audit;

    public DashboardController(ClaimQueue queue,
                               com.warranty.api_gateway.service.UserService users,
                               com.warranty.support.service.AuditService audit, ClaimService claimService, ProductService productService,
                               AccessService accessService) {
        this.claimService = claimService;
        this.productService = productService;
        this.accessService = accessService;
        this.queue = queue;
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/")
    public String dashboard(Authentication authentication, Model model, @RequestParam(defaultValue = "7") int days,
                            @RequestParam(defaultValue = "false") boolean completed) {
        int period = days == 14 ? 14 : 7;
        UserAccount account = accessService.account(authentication);
        UUID customerId = account.getRole() == Role.CUSTOMER ? account.getCustomerId() : null;
        UUID engineerId = account.getRole() == Role.ENGINEER ? account.getEngineerId() : null;
        List<Claim> claims = account.getRole() == Role.DEALER ? List.of()
                : claimService.list(null, null, customerId, engineerId);
        model.addAttribute("claims", claims.stream().limit(6).toList());
        model.addAttribute("claimCount", claims.size());
        if (account.getRole() == Role.CUSTOMER) {
            model.addAttribute("updates", claims.stream()
                    .sorted(java.util.Comparator.comparing(Claim::getStatusChangedAt).reversed()).limit(5).toList());
        }
        var products = customerId != null ? productService.listForCustomer(customerId) : productService.list(null);
        model.addAttribute("products", products.stream().limit(5).toList());
        model.addAttribute("productCount", products.size());

        LocalDate today = LocalDate.now();
        model.addAttribute("today", today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale.forLanguageTag("ru"))));
        model.addAttribute("period", period);
        model.addAttribute("completed", completed);
        DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("dd.MM");
        List<DashboardPoint> dailyPoints = new ArrayList<>();
        long chartTotal = 0;
        for (int daysAgo = period - 1; daysAgo >= 0; daysAgo--) {
            LocalDate day = today.minusDays(daysAgo);
            long count = claims.stream().filter(claim -> ClaimQueue.matchesDay(claim, day, completed)).count();
            dailyPoints.add(new DashboardPoint(day, day.format(dayFormat), count, 0));
            chartTotal += count;
        }
        long dailyMaximum = dailyPoints.stream().mapToLong(DashboardPoint::count).max().orElse(0);
        List<DashboardPoint> chartPoints = dailyPoints.stream()
                .map(point -> new DashboardPoint(point.date(), point.label(), point.count(), dailyMaximum == 0 ? 0
                        : (int) Math.round(point.count() * 100.0 / dailyMaximum)))
                .toList();
        model.addAttribute("chartPoints", chartPoints);
        model.addAttribute("chartTotal", chartTotal);
        var snapshot = queue.load(account,claims);
        model.addAttribute("queue",snapshot);
        var counts = new java.util.HashMap<String,Long>();
        for (String key : List.of("all","active","today","late","waiting","assigned","closed","ready","repair","diagnostics","review","other"))
            counts.put(key,claims.stream().filter(item -> snapshot.matches(item,key)).count());
        counts.put("products",(long)products.size());
        var assignments = snapshot.assignments().values();
        counts.put("done",assignments.stream().filter(item -> item.getFinishedAt()!=null).count());
        if (account.getRole()==Role.ADMIN) {
            counts.put("users",(long)users.accounts().size());
            model.addAttribute("audit",audit.list().stream().limit(5).toList());
            var load = new java.util.TreeMap<String,Integer>();
            for (var item : assignments) {
                if (item.getFinishedAt()==null && item.getEngineer()!=null)
                    load.merge(item.getEngineer().getFullName(),1,Integer::sum);
            }
            model.addAttribute("workload",load);
            model.addAttribute("maxLoad", load.values().stream().max(Integer::compare).orElse(1));
        }
        model.addAttribute("counts",counts);
        model.addAttribute("deadlines",claims.stream().filter(item -> !item.getStatus().isFinal())
                .sorted(Comparator.comparing(Claim::getCreatedAt)).limit(5).toList());
        model.addAttribute("metrics",switch(account.getRole()) {
            case ENGINEER -> List.of(new Metric("assigned","Назначено"),
                    new Metric("diagnostics","Диагностика"), new Metric("repair","В ремонте"));
            case CUSTOMER -> List.of(new Metric("active","В работе"),
                    new Metric("ready","К выдаче"), new Metric("closed","Завершено"));
            case DEALER -> List.of();
            default -> List.of(new Metric("active","В работе"),
                    new Metric("waiting","Без инженера"), new Metric("late","Просрочено"));
        });
        var breakdown = new ArrayList<Segment>();
        double start = 0;
        for (var status : ClaimStatus.values()) {
            long count = claims.stream().filter(item -> item.getStatus() == status).count();
            if (count==0) continue;
            double size = 100.0 * count / claims.size();
            breakdown.add(new Segment(status,count,start,size));
            start += size;
        }
        model.addAttribute("segments",breakdown);
        return "dashboard";
    }

    public record Metric(String key, String label) {}
    public record Segment(ClaimStatus status,long count,double start,double size) {}
    public record DashboardPoint(LocalDate date, String label, long count, int height) {
    }
}
