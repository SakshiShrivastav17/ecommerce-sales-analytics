package com.novacart.service;

import com.novacart.dto.AnalyticsDtos.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@Service
public class ExcelExportService {

    public byte[] generateAnalyticsWorkbook(AnalyticsDashboardDto data) throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = createHeaderStyle(wb);
            CellStyle currencyStyle = createFormatStyle(wb, "$#,##0.00");
            CellStyle pctStyle = createFormatStyle(wb, "0.00\"%\"");

            writeSummarySheet(wb, data.summary(), headerStyle, currencyStyle, pctStyle);
            writeMonthlyTrendsSheet(wb, data.monthlyTrends(), headerStyle, currencyStyle, pctStyle);
            writeTopProductsSheet(wb, data.topProducts(), headerStyle, currencyStyle, pctStyle);
            writeCustomersSheet(wb, data.highValueCustomers(), headerStyle, currencyStyle);
            writeRepeatPurchaseSheet(wb, data.repeatPurchaseBehavior(), headerStyle, currencyStyle, pctStyle);
            writeRegionalSheet(wb, data.regionalPerformance(), headerStyle, currencyStyle, pctStyle);

            wb.write(out);
            return out.toByteArray();
        }
    }

    private void writeSummarySheet(
        Workbook wb, ExecutiveSummaryDto s, CellStyle headerStyle, CellStyle currencyStyle, CellStyle pctStyle
    ) {
        Sheet sheet = wb.createSheet("Executive Summary");
        writeHeaderRow(sheet, headerStyle, "Metric", "Value");

        Object[][] rows = {
            {"Gross Revenue", s.grossRevenue(), currencyStyle},
            {"Gross Profit", s.grossProfit(), currencyStyle},
            {"Profit Margin %", s.profitMarginPct(), pctStyle},
            {"Total Orders", s.totalOrders(), null},
            {"Active Customers", s.totalCustomers(), null},
            {"Repeat Customers (2+ Orders)", s.repeatCustomers(), null},
            {"Repeat Purchase Rate %", s.repeatPurchaseRatePct(), pctStyle},
            {"Average Order Value (AOV)", s.averageOrderValue(), currencyStyle},
            {"Total Units Sold", s.totalUnitsSold(), null}
        };

        for (int i = 0; i < rows.length; i++) {
            Row r = sheet.createRow(i + 1);
            r.createCell(0).setCellValue((String) rows[i][0]);
            Cell valCell = r.createCell(1);
            Object val = rows[i][1];
            if (val instanceof BigDecimal bd) {
                valCell.setCellValue(bd.doubleValue());
            } else if (val instanceof Number num) {
                valCell.setCellValue(num.doubleValue());
            }
            if (rows[i][2] != null) {
                valCell.setCellStyle((CellStyle) rows[i][2]);
            }
        }
        autoSizeColumns(sheet, 2);
    }

    private void writeMonthlyTrendsSheet(
        Workbook wb, List<MonthlyTrendDto> list, CellStyle headerStyle, CellStyle currencyStyle, CellStyle pctStyle
    ) {
        Sheet sheet = wb.createSheet("Monthly Revenue Trends");
        writeHeaderRow(sheet, headerStyle,
            "Month", "Total Orders", "Active Customers", "Revenue", "Avg Order Value", "MoM Growth %", "Cumulative Revenue"
        );
        for (int i = 0; i < list.size(); i++) {
            MonthlyTrendDto m = list.get(i);
            Row r = sheet.createRow(i + 1);
            r.createCell(0).setCellValue(m.monthKey());
            r.createCell(1).setCellValue(m.totalOrders());
            r.createCell(2).setCellValue(m.activeCustomers());
            setCurrency(r.createCell(3), m.revenue(), currencyStyle);
            setCurrency(r.createCell(4), m.avgOrderValue(), currencyStyle);
            Cell momCell = r.createCell(5);
            if (m.momGrowthPct() != null) {
                momCell.setCellValue(m.momGrowthPct());
                momCell.setCellStyle(pctStyle);
            } else {
                momCell.setCellValue("-");
            }
            setCurrency(r.createCell(6), m.cumulativeRevenue(), currencyStyle);
        }
        autoSizeColumns(sheet, 7);
    }

    private void writeTopProductsSheet(
        Workbook wb, List<TopProductDto> list, CellStyle headerStyle, CellStyle currencyStyle, CellStyle pctStyle
    ) {
        Sheet sheet = wb.createSheet("Top Products");
        writeHeaderRow(sheet, headerStyle,
            "Rank", "SKU", "Product Name", "Category", "Units Sold", "Total Revenue", "Gross Profit", "Margin %", "Revenue Share %", "Margin Tier"
        );
        for (int i = 0; i < list.size(); i++) {
            TopProductDto p = list.get(i);
            Row r = sheet.createRow(i + 1);
            r.createCell(0).setCellValue(p.revenueRank());
            r.createCell(1).setCellValue(p.sku());
            r.createCell(2).setCellValue(p.productName());
            r.createCell(3).setCellValue(p.categoryName());
            r.createCell(4).setCellValue(p.unitsSold());
            setCurrency(r.createCell(5), p.totalRevenue(), currencyStyle);
            setCurrency(r.createCell(6), p.grossProfit(), currencyStyle);
            setPct(r.createCell(7), p.marginPct(), pctStyle);
            setPct(r.createCell(8), p.revenueSharePct(), pctStyle);
            r.createCell(9).setCellValue(p.marginTier());
        }
        autoSizeColumns(sheet, 10);
    }

    private void writeCustomersSheet(
        Workbook wb, List<HighValueCustomerDto> list, CellStyle headerStyle, CellStyle currencyStyle
    ) {
        Sheet sheet = wb.createSheet("High-Value Customers");
        writeHeaderRow(sheet, headerStyle,
            "Rank", "Customer Name", "Email", "Region", "City", "Orders", "Total Spent", "AOV", "Segment Tier", "LTV Benchmark"
        );
        for (int i = 0; i < list.size(); i++) {
            HighValueCustomerDto c = list.get(i);
            Row r = sheet.createRow(i + 1);
            r.createCell(0).setCellValue(c.valueRank());
            r.createCell(1).setCellValue(c.fullName());
            r.createCell(2).setCellValue(c.email());
            r.createCell(3).setCellValue(c.region());
            r.createCell(4).setCellValue(c.city());
            r.createCell(5).setCellValue(c.orderCount());
            setCurrency(r.createCell(6), c.totalSpent(), currencyStyle);
            setCurrency(r.createCell(7), c.avgOrderValue(), currencyStyle);
            r.createCell(8).setCellValue(c.customerTier());
            r.createCell(9).setCellValue(c.ltvBenchmark());
        }
        autoSizeColumns(sheet, 10);
    }

    private void writeRepeatPurchaseSheet(
        Workbook wb, List<RepeatPurchaseBucketDto> list, CellStyle headerStyle, CellStyle currencyStyle, CellStyle pctStyle
    ) {
        Sheet sheet = wb.createSheet("Repeat Purchase Behavior");
        writeHeaderRow(sheet, headerStyle,
            "Frequency Bucket", "Customer Count", "Bucket Revenue", "Revenue Share %", "Avg Days Between Orders"
        );
        for (int i = 0; i < list.size(); i++) {
            RepeatPurchaseBucketDto b = list.get(i);
            Row r = sheet.createRow(i + 1);
            r.createCell(0).setCellValue(b.frequencyBucket());
            r.createCell(1).setCellValue(b.customerCount());
            setCurrency(r.createCell(2), b.bucketRevenue(), currencyStyle);
            setPct(r.createCell(3), b.revenueSharePct(), pctStyle);
            r.createCell(4).setCellValue(b.avgDaysBetweenOrders());
        }
        autoSizeColumns(sheet, 5);
    }

    private void writeRegionalSheet(
        Workbook wb, List<RegionalSalesDto> list, CellStyle headerStyle, CellStyle currencyStyle, CellStyle pctStyle
    ) {
        Sheet sheet = wb.createSheet("Regional Performance");
        writeHeaderRow(sheet, headerStyle,
            "Region", "Total Orders", "Unique Customers", "Total Revenue", "Avg Order Value", "Revenue Share %", "Top Category"
        );
        for (int i = 0; i < list.size(); i++) {
            RegionalSalesDto reg = list.get(i);
            Row r = sheet.createRow(i + 1);
            r.createCell(0).setCellValue(reg.region());
            r.createCell(1).setCellValue(reg.totalOrders());
            r.createCell(2).setCellValue(reg.uniqueCustomers());
            setCurrency(r.createCell(3), reg.totalRevenue(), currencyStyle);
            setCurrency(r.createCell(4), reg.avgOrderValue(), currencyStyle);
            setPct(r.createCell(5), reg.revenueSharePct(), pctStyle);
            r.createCell(6).setCellValue(reg.topCategory());
        }
        autoSizeColumns(sheet, 7);
    }

    private void writeHeaderRow(Sheet sheet, CellStyle style, String... titles) {
        Row header = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            Cell c = header.createCell(i);
            c.setCellValue(titles[i]);
            c.setCellStyle(style);
        }
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle createFormatStyle(Workbook wb, String pattern) {
        CellStyle style = wb.createCellStyle();
        style.setDataFormat(wb.createDataFormat().getFormat(pattern));
        return style;
    }

    private void setCurrency(Cell cell, BigDecimal val, CellStyle style) {
        cell.setCellValue(val != null ? val.doubleValue() : 0.0);
        cell.setCellStyle(style);
    }

    private void setPct(Cell cell, Double val, CellStyle style) {
        cell.setCellValue(val != null ? val : 0.0);
        cell.setCellStyle(style);
    }

    private void autoSizeColumns(Sheet sheet, int count) {
        for (int col = 0; col < count; col++) {
            int maxLen = 12;
            for (int r = 0; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Cell cell = row.getCell(col);
                if (cell == null) continue;
                int len = cell.toString().length();
                if (len > maxLen) maxLen = len;
            }
            sheet.setColumnWidth(col, Math.min(maxLen + 4, 42) * 256);
        }
    }
}
