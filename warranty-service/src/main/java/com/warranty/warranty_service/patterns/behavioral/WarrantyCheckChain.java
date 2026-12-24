package com.warranty.warranty_service.patterns.behavioral;

import com.warranty.contracts.domain.Product;

import java.time.LocalDate;

public class WarrantyCheckChain {
    private final WarrantyCheck first;

    public WarrantyCheckChain() {
        first = new WarrantyPeriodCheck();
        first.linkWith(new WarrantyExclusionCheck()).linkWith(new WarrantyApprovalCheck());
    }

    public Decision evaluate(Product product, String issueType, LocalDate date) {
        return first.evaluate(new Context(product, issueType, date));
    }

    private abstract static class WarrantyCheck {
        private WarrantyCheck next;

        WarrantyCheck linkWith(WarrantyCheck next) {
            this.next = next;
            return next;
        }

        Decision evaluate(Context context) {
            Decision decision = check(context);
            if (decision != null) return decision;
            return next == null ? new Decision(true, "Гарантийная проверка пройдена") : next.evaluate(context);
        }

        protected abstract Decision check(Context context);
    }

    private static final class WarrantyPeriodCheck extends WarrantyCheck {
        @Override
        protected Decision check(Context context) {
            LocalDate endDate = context.product().getWarrantyEndDate();
            boolean expired = endDate == null || context.date().isAfter(endDate);
            return expired ? new Decision(false, "Гарантийный срок истёк " + endDate) : null;
        }
    }

    private static final class WarrantyExclusionCheck extends WarrantyCheck {
        @Override
        protected Decision check(Context context) {
            Product product = context.product();
            boolean excluded = product.getWarrantyRule() != null && product.getWarrantyRule().excludes(context.issueType());
            return excluded ? new Decision(false, "Неисправность входит в исключения правила гарантии") : null;
        }
    }

    private static final class WarrantyApprovalCheck extends WarrantyCheck {
        @Override
        protected Decision check(Context context) {
            LocalDate endDate = context.product().getWarrantyEndDate();
            return new Decision(true, "Гарантия активна до " + endDate + "; неисправность не входит в исключения");
        }
    }

    public record Context(Product product, String issueType, LocalDate date) { }
    public record Decision(boolean warranty, String reason) { }
}
