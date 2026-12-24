package com.warranty.api_gateway.service;
import com.warranty.contracts.service.ReportData;
import com.warranty.contracts.service.BusinessException;

import com.warranty.support.service.RestClients;

import com.warranty.support.service.AuditService;

import com.warranty.contracts.domain.AuditLog;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportService {
    private final RestClient client;
    private final AuditService auditService;

    public ReportService(@Value("${services.claims.url}") String baseUrl, AuditService auditService) {
        this.client = RestClients.create(baseUrl);
        this.auditService = auditService;
    }

    public ReportData build(LocalDate from, LocalDate to) {
        return client.get().uri("/reports?from={from}&to={to}", from, to).retrieve().body(ReportData.class);
    }

    public byte[] export(ReportData data) {
        return client.get().uri("/reports/export?from={from}&to={to}", data.from(), data.to())
                .retrieve().body(byte[].class);
    }

    public byte[] exportAudit(List<AuditLog> entries) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Протокол");
            Row header = sheet.createRow(0);
            CellStyle style = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            style.setFont(font);
            String[] titles = {"Дата", "Уровень", "Модуль", "Действие", "Объект", "ID", "Пользователь", "Роль", "Детали"};
            for (int index = 0; index < titles.length; index++) {
                header.createCell(index).setCellValue(titles[index]);
                header.getCell(index).setCellStyle(style);
            }
            int rowNumber = 1;
            for (AuditLog entry : entries) {
                Row row = sheet.createRow(rowNumber++);
                row.createCell(0).setCellValue(entry.getCreatedAt().toString());
                row.createCell(1).setCellValue(entry.getLevel().name());
                row.createCell(2).setCellValue(entry.getModule());
                row.createCell(3).setCellValue(entry.getAction());
                row.createCell(4).setCellValue(entry.getEntityType());
                row.createCell(5).setCellValue(entry.getEntityId() == null ? "" : entry.getEntityId());
                row.createCell(6).setCellValue(entry.getActor());
                row.createCell(7).setCellValue(entry.getActorRole() == null ? "system" : entry.getActorRole().getLabel());
                row.createCell(8).setCellValue(entry.getDetails() == null ? "" : entry.getDetails());
            }
            for (int index = 0; index < titles.length; index++) sheet.autoSizeColumn(index);
            workbook.write(output);
            auditService.info("Report", "AUDIT_EXPORT", "AuditLog", null, "Выгружен протокол действий");
            return output.toByteArray();
        } catch (IOException exception) {
            throw new BusinessException("Не удалось выгрузить протокол", exception);
        }
    }
}
