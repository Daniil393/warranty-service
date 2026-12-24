package com.warranty.claims_service.service;

import com.warranty.support.service.AuditService;
import com.warranty.contracts.domain.Claim;
import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.PartStatus;
import com.warranty.contracts.domain.RepairCase;
import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.ReportData;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReportService {
    private final ClaimService claimService;
    private final RepairClient repairClient;
    private final AuditService auditService;
    private final int slaHours;

    public ReportService(ClaimService claimService, RepairClient repairClient, AuditService auditService,
                         @Value("${app.sla-hours:72}") int slaHours) {
        this.claimService = claimService;
        this.repairClient = repairClient;
        this.auditService = auditService;
        this.slaHours = slaHours;
    }

    public ReportData build(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        List<Claim> allClaims = claimService.list(null, null, null, null);
        List<Claim> createdInPeriod = allClaims.stream().filter(claim -> inPeriod(claim.getCreatedAt(), from, to)).toList();
        List<RepairCase> repairs = repairClient.list(null);
        Map<UUID, RepairCase> repairsByClaim = repairs.stream()
                .collect(Collectors.toMap(RepairCase::getClaimId, repair -> repair));
        Map<UUID, Claim> claimsById = allClaims.stream().collect(Collectors.toMap(Claim::getId, claim -> claim));

        LocalDateTime now = LocalDateTime.now();
        List<ReportData.SlaRow> slaRows = createdInPeriod.stream().map(claim -> {
            RepairCase repair = repairsByClaim.get(claim.getId());
            double hours = round(ClaimSla.processingTime(claim, now).toMillis() / 3_600_000.0);
            return new ReportData.SlaRow(claim.getId(), claim.getCreatedAt(), claim.getStatus().getLabel(),
                    repair == null || repair.getEngineer() == null ? "—" : repair.getEngineer().getServiceCenter(),
                    repair == null || repair.getEngineer() == null ? "—" : repair.getEngineer().getFullName(),
                    hours, !ClaimSla.exceeded(claim, slaHours, now));
        }).toList();
        long met = slaRows.stream().filter(ReportData.SlaRow::met).count();
        double slaPercent = slaRows.isEmpty() ? 0 : round(met * 100.0 / slaRows.size());
        double averageClosed = round(createdInPeriod.stream().filter(claim -> claim.getClosedAt() != null)
                .mapToLong(claim -> ClaimSla.processingTime(claim, now).toMillis())
                .average().orElse(0) / 3_600_000.0);

        List<ReportData.ExpenseRow> expenseRows = repairs.stream()
                .filter(repair -> claimsById.containsKey(repair.getClaimId()))
                .filter(repair -> claimsById.get(repair.getClaimId()).getClosedAt() != null
                        && inPeriod(claimsById.get(repair.getClaimId()).getClosedAt(), from, to))
                .map(repair -> {
                    Claim claim = claimsById.get(repair.getClaimId());
                    BigDecimal parts = repairClient.parts(repair.getId()).stream()
                            .filter(order -> order.getStatus() != PartStatus.CANCELLED)
                            .map(order -> order.getCost() == null ? BigDecimal.ZERO : order.getCost())
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal work = repair.getCost() == null ? BigDecimal.ZERO : repair.getCost();
                    return new ReportData.ExpenseRow(claim.getId(), claim.getClosedAt(), claim.getProduct().getModel(),
                            repair.getEngineer().getServiceCenter(),
                            repair.getResult() == null ? "—" : repair.getResult().getLabel(), work, parts);
                }).toList();
        BigDecimal totalWork = expenseRows.stream().map(ReportData.ExpenseRow::workCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalParts = expenseRows.stream().map(ReportData.ExpenseRow::partsCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal averageExpenses = expenseRows.isEmpty() ? BigDecimal.ZERO
                : totalWork.add(totalParts).divide(BigDecimal.valueOf(expenseRows.size()), 2, RoundingMode.HALF_UP);

        List<Claim> reportClaims = createdInPeriod.stream().filter(claim -> claim.getStatus() != ClaimStatus.CANCELLED).toList();
        record IssueModel(String issueType, String model) { }
        Map<IssueModel, List<Claim>> groups = reportClaims.stream()
                .collect(Collectors.groupingBy(claim -> new IssueModel(claim.getIssueType(), claim.getProduct().getModel())));
        List<ReportData.FailureRow> failureRows = new ArrayList<>();
        List<Map.Entry<IssueModel, List<Claim>>> sortedGroups = groups.entrySet().stream()
                .sorted(Map.Entry.<IssueModel, List<Claim>>comparingByValue(Comparator.comparingInt(List::size)).reversed())
                .toList();
        long topFive = 0;
        for (int index = 0; index < sortedGroups.size(); index++) {
            Map.Entry<IssueModel, List<Claim>> entry = sortedGroups.get(index);
            long count = entry.getValue().size();
            long rejected = entry.getValue().stream().filter(claim -> claim.getStatus() == ClaimStatus.REJECTED).count();
            double share = reportClaims.isEmpty() ? 0 : round(count * 100.0 / reportClaims.size());
            failureRows.add(new ReportData.FailureRow(index + 1, entry.getKey().issueType(), entry.getKey().model(), count, share, rejected));
            if (index < 5) topFive += count;
        }
        double topFiveShare = reportClaims.isEmpty() ? 0 : round(topFive * 100.0 / reportClaims.size());
        return new ReportData(from, to, slaHours, slaRows, met, slaPercent, averageClosed,
                expenseRows, totalWork, totalParts, averageExpenses, failureRows, reportClaims.size(), topFiveShare);
    }

    public byte[] export(ReportData data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            createSlaSheet(workbook, data);
            createExpenseSheet(workbook, data);
            createFailureSheet(workbook, data);
            workbook.write(output);
            auditService.info("Report", "EXPORT", "Report", null, "Выгружены отчёты за " + data.from() + " — " + data.to());
            return output.toByteArray();
        } catch (IOException exception) {
            auditService.error("Report", "EXPORT_ERROR", "Report", null, "Ошибка формирования Excel");
            throw new BusinessException("Не удалось сформировать Excel-отчёт", exception);
        }
    }

    private void createSlaSheet(Workbook workbook, ReportData data) {
        Sheet sheet = workbook.createSheet("SLA");
        createHeader(workbook, sheet, "Номер заявки", "Дата создания", "Статус", "Сервисный центр", "Инженер",
                "Норматив, ч", "Факт, ч", "Срок соблюдён");
        int rowNumber = 1;
        for (ReportData.SlaRow item : data.slaRows()) {
            Row row = sheet.createRow(rowNumber++);
            row.createCell(0).setCellValue(item.claimId().toString());
            row.createCell(1).setCellValue(item.createdAt().toString());
            row.createCell(2).setCellValue(item.status());
            row.createCell(3).setCellValue(item.serviceCenter());
            row.createCell(4).setCellValue(item.engineer());
            row.createCell(5).setCellValue(data.slaHours());
            row.createCell(6).setCellValue(item.actualHours());
            row.createCell(7).setCellValue(item.met() ? "Да" : "Нет");
        }
        sheet.createRow(rowNumber + 1).createCell(0).setCellValue("Всего заявок: " + data.slaRows().size());
        sheet.createRow(rowNumber + 2).createCell(0).setCellValue("В срок: " + data.slaMetCount());
        sheet.createRow(rowNumber + 3).createCell(0).setCellValue("SLA, %: " + data.slaPercent());
        sheet.createRow(rowNumber + 4).createCell(0).setCellValue("Среднее время закрытия, ч: " + data.averageClosedHours());
        autoSize(sheet, 8);
    }

    private void createExpenseSheet(Workbook workbook, ReportData data) {
        Sheet sheet = workbook.createSheet("Расходы");
        createHeader(workbook, sheet, "Номер заявки", "Дата закрытия", "Модель", "Сервисный центр", "Результат",
                "Стоимость работ", "Стоимость деталей", "Всего");
        int rowNumber = 1;
        for (ReportData.ExpenseRow item : data.expenseRows()) {
            Row row = sheet.createRow(rowNumber++);
            row.createCell(0).setCellValue(item.claimId().toString());
            row.createCell(1).setCellValue(item.closedAt().toString());
            row.createCell(2).setCellValue(item.model());
            row.createCell(3).setCellValue(item.serviceCenter());
            row.createCell(4).setCellValue(item.result());
            row.createCell(5).setCellValue(item.workCost().doubleValue());
            row.createCell(6).setCellValue(item.partsCost().doubleValue());
            row.createCell(7).setCellValue(item.getTotalCost().doubleValue());
        }
        sheet.createRow(rowNumber + 1).createCell(0).setCellValue("Стоимость работ: " + data.totalWork());
        sheet.createRow(rowNumber + 2).createCell(0).setCellValue("Стоимость деталей: " + data.totalParts());
        sheet.createRow(rowNumber + 3).createCell(0).setCellValue("Общие расходы: " + data.getTotalExpenses());
        sheet.createRow(rowNumber + 4).createCell(0).setCellValue("Средние расходы: " + data.averageExpenses());
        autoSize(sheet, 8);
    }

    private void createFailureSheet(Workbook workbook, ReportData data) {
        Sheet sheet = workbook.createSheet("Топ поломок");
        createHeader(workbook, sheet, "Место", "Тип неисправности", "Модель", "Количество", "Доля, %", "Отклонено");
        int rowNumber = 1;
        for (ReportData.FailureRow item : data.failureRows()) {
            Row row = sheet.createRow(rowNumber++);
            row.createCell(0).setCellValue(item.rank());
            row.createCell(1).setCellValue(item.issueType());
            row.createCell(2).setCellValue(item.model());
            row.createCell(3).setCellValue(item.count());
            row.createCell(4).setCellValue(item.share());
            row.createCell(5).setCellValue(item.rejected());
        }
        sheet.createRow(rowNumber + 1).createCell(0).setCellValue("Всего заявок: " + data.totalWarrantyClaims());
        sheet.createRow(rowNumber + 2).createCell(0).setCellValue("Типов неисправностей: " + data.failureRows().size());
        sheet.createRow(rowNumber + 3).createCell(0).setCellValue("Доля топ-5, %: " + data.topFiveShare());
        autoSize(sheet, 6);
    }

    private void createHeader(Workbook workbook, Sheet sheet, String... headers) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        Row row = sheet.createRow(0);
        for (int index = 0; index < headers.length; index++) {
            row.createCell(index).setCellValue(headers[index]);
            row.getCell(index).setCellStyle(style);
        }
    }

    private void autoSize(Sheet sheet, int columns) {
        for (int index = 0; index < columns; index++) sheet.autoSizeColumn(index);
    }

    private boolean inPeriod(LocalDateTime value, LocalDate from, LocalDate to) {
        LocalDate date = value.toLocalDate();
        return !date.isBefore(from) && !date.isAfter(to);
    }

    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) throw new BusinessException("Укажите корректный период отчёта");
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
