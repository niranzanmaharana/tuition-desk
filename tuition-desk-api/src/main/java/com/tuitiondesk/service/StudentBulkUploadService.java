package com.tuitiondesk.service;

import com.tuitiondesk.view.StudentBulkRowResultView;
import com.tuitiondesk.view.StudentBulkUploadView;
import com.tuitiondesk.view.StudentView;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.util.AppDateFormats;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.FormulaError;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class StudentBulkUploadService {

    public static final String[] TEMPLATE_HEADERS = {
            "Full Name",
            "Date of Birth",
            "Gender",
            "Parent/Guardian Name",
            "Contact Number",
            "Email",
            "Address",
            "Class/Grade",
            "Registration Date"
    };

    private static final String[] RESULT_EXTRA_HEADERS = {"Upload Status", "Exception", "Student ID"};
    private static final Set<String> VALID_GENDERS = Set.of("MALE", "FEMALE", "OTHER");
    private static final DataFormatter DATA_FORMATTER = new DataFormatter(Locale.ROOT);

    private final StudentService studentService;
    private final EntitlementService entitlementService;

    public StudentBulkUploadService(StudentService studentService, EntitlementService entitlementService) {
        this.studentService = studentService;
        this.entitlementService = entitlementService;
    }

    public byte[] buildTemplate() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_BULK_UPLOAD, false);
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Students");
            Row header = sheet.createRow(0);
            CellStyle headerStyle = headerStyle(workbook);
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(TEMPLATE_HEADERS[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 22 * 256);
            }

            Row sample = sheet.createRow(1);
            sample.createCell(0).setCellValue("Asha Kumar");
            sample.createCell(1).setCellValue(AppDateFormats.dateExample());
            sample.createCell(2).setCellValue("FEMALE");
            sample.createCell(3).setCellValue("Ravi Kumar");
            sample.createCell(4).setCellValue("9876543210");
            sample.createCell(5).setCellValue("asha@example.com");
            sample.createCell(6).setCellValue("12 MG Road, City");
            sample.createCell(7).setCellValue("Grade 8");
            sample.createCell(8).setCellValue(AppDateFormats.format(LocalDate.now()));

            Sheet guide = workbook.createSheet("Instructions");
            guide.createRow(0).createCell(0).setCellValue("Instructions");
            guide.createRow(1).createCell(0).setCellValue("1. Fill student details in the Students sheet. Keep the header row as-is.");
            guide.createRow(2).createCell(0).setCellValue("2. Full Name is required. Other columns are optional.");
            guide.createRow(3).createCell(0).setCellValue("3. " + AppDateFormats.dateInstruction());
            guide.createRow(4).createCell(0).setCellValue("4. Gender must be one of: MALE, FEMALE, OTHER (case-insensitive).");
            guide.createRow(5).createCell(0).setCellValue("5. Registration Date is optional; blank uses today's date.");
            guide.createRow(6).createCell(0).setCellValue("6. Delete the sample row before uploading real data.");
            guide.setColumnWidth(0, 100 * 256);

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Could not generate student upload template: " + ex.getMessage(), ex);
        }
    }

    public StudentBulkUploadView upload(MultipartFile file) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_BULK_UPLOAD, true);
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Upload file is required");
        }
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
            throw new RuntimeException("Only Excel files (.xlsx) are supported");
        }

        List<StudentBulkRowResultView> rows = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook workbook = new XSSFWorkbook(in)) {
            Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null) {
                throw new RuntimeException("Excel file has no sheets");
            }

            Row headerRow = sheet.getRow(0);
            Map<String, Integer> headerIndex = mapHeaders(headerRow);
            if (!headerIndex.containsKey(normalizeHeader("Full Name"))) {
                throw new RuntimeException("Template header 'Full Name' is required");
            }

            int lastRow = sheet.getLastRowNum();
            for (int r = 1; r <= lastRow; r++) {
                Row excelRow = sheet.getRow(r);
                if (isBlankRow(excelRow, headerIndex.size())) {
                    continue;
                }
                rows.add(processRow(r + 1, excelRow, headerIndex));
            }
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RuntimeException("Could not read Excel file: " + ex.getMessage(), ex);
        }

        if (rows.isEmpty()) {
            throw new RuntimeException("No student rows found in the uploaded file");
        }

        StudentBulkUploadView response = new StudentBulkUploadView();
        response.setRows(rows);
        response.setTotalRows(rows.size());
        response.setSuccessCount((int) rows.stream().filter(row -> "SUCCESS".equals(row.getStatus())).count());
        response.setFailedCount((int) rows.stream().filter(row -> !"SUCCESS".equals(row.getStatus())).count());
        return response;
    }

    public byte[] buildResultExcel(StudentBulkUploadView result) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_BULK_UPLOAD, false);
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Upload Results");
            CellStyle headerStyle = headerStyle(workbook);
            CellStyle successStyle = statusStyle(workbook, false);
            CellStyle failedStyle = statusStyle(workbook, true);

            Row header = sheet.createRow(0);
            String[] headers = new String[TEMPLATE_HEADERS.length + RESULT_EXTRA_HEADERS.length];
            System.arraycopy(TEMPLATE_HEADERS, 0, headers, 0, TEMPLATE_HEADERS.length);
            System.arraycopy(RESULT_EXTRA_HEADERS, 0, headers, TEMPLATE_HEADERS.length, RESULT_EXTRA_HEADERS.length);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 20 * 256);
            }
            sheet.setColumnWidth(TEMPLATE_HEADERS.length + 1, 40 * 256);

            int rowIdx = 1;
            for (StudentBulkRowResultView row : result.getRows()) {
                Row excelRow = sheet.createRow(rowIdx++);
                excelRow.createCell(0).setCellValue(nullToEmpty(row.getFullName()));
                excelRow.createCell(1).setCellValue(AppDateFormats.format(row.getDateOfBirth()));
                excelRow.createCell(2).setCellValue(nullToEmpty(row.getGender()));
                excelRow.createCell(3).setCellValue(nullToEmpty(row.getParentName()));
                excelRow.createCell(4).setCellValue(nullToEmpty(row.getContactNumber()));
                excelRow.createCell(5).setCellValue(nullToEmpty(row.getEmail()));
                excelRow.createCell(6).setCellValue(nullToEmpty(row.getAddress()));
                excelRow.createCell(7).setCellValue(nullToEmpty(row.getClassGrade()));
                excelRow.createCell(8).setCellValue(AppDateFormats.format(row.getRegistrationDate()));

                Cell statusCell = excelRow.createCell(9);
                statusCell.setCellValue(nullToEmpty(row.getStatus()));
                statusCell.setCellStyle("SUCCESS".equals(row.getStatus()) ? successStyle : failedStyle);

                excelRow.createCell(10).setCellValue(nullToEmpty(row.getException()));
                excelRow.createCell(11).setCellValue(row.getStudentId() != null ? String.valueOf(row.getStudentId()) : "");
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Could not generate upload result Excel: " + ex.getMessage(), ex);
        }
    }

    private StudentBulkRowResultView processRow(int rowNumber, Row excelRow, Map<String, Integer> headerIndex) {
        StudentBulkRowResultView result = new StudentBulkRowResultView();
        result.setRowNumber(rowNumber);

        try {
            String fullName = cellString(excelRow, headerIndex, "Full Name", rowNumber);
            String dobRaw = cellString(excelRow, headerIndex, "Date of Birth", rowNumber);
            String genderRaw = cellString(excelRow, headerIndex, "Gender", rowNumber);
            String parentName = cellString(excelRow, headerIndex, "Parent/Guardian Name", rowNumber);
            String contactNumber = cellString(excelRow, headerIndex, "Contact Number", rowNumber);
            String email = cellString(excelRow, headerIndex, "Email", rowNumber);
            String address = cellString(excelRow, headerIndex, "Address", rowNumber);
            String classGrade = cellString(excelRow, headerIndex, "Class/Grade", rowNumber);
            String registrationRaw = cellString(excelRow, headerIndex, "Registration Date", rowNumber);

            result.setFullName(fullName);
            result.setParentName(emptyToNull(parentName));
            result.setContactNumber(emptyToNull(contactNumber));
            result.setEmail(emptyToNull(email));
            result.setAddress(emptyToNull(address));
            result.setClassGrade(emptyToNull(classGrade));

            if (fullName == null || fullName.isBlank()) {
                throw fieldError(rowNumber, "Full Name", null, "Full Name is required");
            }

            LocalDate dob = parseDate(dobRaw, "Date of Birth", rowNumber);
            result.setDateOfBirth(dob);

            String gender = emptyToNull(genderRaw);
            if (gender != null) {
                gender = gender.trim().toUpperCase(Locale.ROOT);
                if (!VALID_GENDERS.contains(gender)) {
                    throw fieldError(rowNumber, "Gender", genderRaw,
                            "Gender must be MALE, FEMALE, or OTHER (case-insensitive)");
                }
            }
            result.setGender(gender);

            LocalDate registrationDate = parseDate(registrationRaw, "Registration Date", rowNumber);
            if (registrationDate == null) {
                registrationDate = LocalDate.now();
            }
            result.setRegistrationDate(registrationDate);

            if (email != null && !email.isBlank() && !email.contains("@")) {
                throw fieldError(rowNumber, "Email", email, "Invalid email format");
            }

            StudentView dto = new StudentView();
            dto.setFullName(fullName.trim());
            dto.setDateOfBirth(dob);
            dto.setGender(gender);
            dto.setParentName(emptyToNull(parentName));
            dto.setContactNumber(emptyToNull(contactNumber));
            dto.setEmail(emptyToNull(email));
            dto.setAddress(emptyToNull(address));
            dto.setClassGrade(emptyToNull(classGrade));
            dto.setRegistrationDate(registrationDate);
            dto.setStatus("ACTIVE");

            StudentView saved = studentService.registerStudentIsolated(dto);
            result.setStudentId(saved.getId());
            result.setStatus("SUCCESS");
            result.setException(null);
        } catch (Exception ex) {
            result.setStatus("FAILED");
            result.setException(formatRowException(rowNumber, ex));
        }
        return result;
    }

    private Map<String, Integer> mapHeaders(Row headerRow) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (headerRow == null) {
            throw new RuntimeException("Header row is missing");
        }
        short last = headerRow.getLastCellNum();
        for (int i = 0; i < last; i++) {
            String raw = DATA_FORMATTER.formatCellValue(headerRow.getCell(i));
            if (raw == null || raw.isBlank()) {
                continue;
            }
            map.put(normalizeHeader(raw), i);
        }
        return map;
    }

    private String cellString(Row row, Map<String, Integer> headerIndex, String header, int rowNumber) {
        Integer idx = headerIndex.get(normalizeHeader(header));
        if (idx == null || row == null) {
            return null;
        }
        Cell cell = row.getCell(idx);
        if (cell == null) {
            return null;
        }
        try {
            return readCellAsString(cell);
        } catch (Exception ex) {
            throw fieldError(rowNumber, header, safePreview(cell),
                    "Could not read cell value (" + describeCellType(cell) + "): " + rootMessage(ex));
        }
    }

    private String readCellAsString(Cell cell) {
        CellType type = cell.getCellType();
        if (type == CellType.FORMULA) {
            type = cell.getCachedFormulaResultType();
        }

        switch (type) {
            case BLANK:
                return null;
            case STRING:
                String text = cell.getStringCellValue();
                return text != null ? text.trim() : null;
            case BOOLEAN:
                return Boolean.toString(cell.getBooleanCellValue());
            case ERROR:
                return "ERROR:" + FormulaError.forInt(cell.getErrorCellValue()).getString();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return AppDateFormats.format(cell.getLocalDateTimeCellValue().toLocalDate());
                }
                // Prefer formatted text so phone numbers keep leading zeros / avoid .0
                String formatted = DATA_FORMATTER.formatCellValue(cell);
                return formatted != null ? formatted.trim() : null;
            default:
                String fallback = DATA_FORMATTER.formatCellValue(cell);
                return fallback != null ? fallback.trim() : null;
        }
    }

    private LocalDate parseDate(String raw, String fieldLabel, int rowNumber) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        try {
            return AppDateFormats.parseDate(value);
        } catch (DateTimeParseException ignored) {
            // try Excel serial below
        }
        // Excel serial as plain number string
        try {
            double serial = Double.parseDouble(value);
            if (DateUtil.isValidExcelDate(serial)) {
                return DateUtil.getJavaDate(serial).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            }
        } catch (Exception ignored) {
            // continue
        }
        throw fieldError(rowNumber, fieldLabel, value, AppDateFormats.invalidDateMessage());
    }

    private static RuntimeException fieldError(int rowNumber, String column, String value, String detail) {
        StringBuilder msg = new StringBuilder();
        msg.append("Row ").append(rowNumber);
        msg.append(", column '").append(column).append("'");
        if (value != null && !value.isBlank()) {
            msg.append(", value '").append(truncate(value, 80)).append("'");
        }
        msg.append(": ").append(detail);
        return new RuntimeException(msg.toString());
    }

    private static String formatRowException(int rowNumber, Exception ex) {
        String message = rootMessage(ex);
        if (message == null || message.isBlank()) {
            message = ex.getClass().getSimpleName();
        }
        if (message.regionMatches(true, 0, "Row " + rowNumber, 0, ("Row " + rowNumber).length())) {
            return message;
        }
        return "Row " + rowNumber + ": " + message;
    }

    private static String rootMessage(Throwable ex) {
        Throwable current = ex;
        String message = current.getMessage();
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                message = current.getMessage();
            }
        }
        return message;
    }

    private static String describeCellType(Cell cell) {
        CellType type = cell.getCellType();
        if (type == CellType.FORMULA) {
            return "formula -> " + cell.getCachedFormulaResultType().name().toLowerCase(Locale.ROOT);
        }
        return type.name().toLowerCase(Locale.ROOT);
    }

    private static String safePreview(Cell cell) {
        try {
            String formatted = DATA_FORMATTER.formatCellValue(cell);
            if (formatted != null && !formatted.isBlank()) {
                return truncate(formatted.trim(), 80);
            }
        } catch (Exception ignored) {
            // ignore and try raw string
        }
        try {
            if (cell.getCellType() == CellType.STRING) {
                return truncate(cell.getStringCellValue(), 80);
            }
        } catch (Exception ignored) {
            // ignore
        }
        return null;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= max) {
            return trimmed;
        }
        return trimmed.substring(0, max) + "...";
    }

    private boolean isBlankRow(Row row, int columns) {
        if (row == null) {
            return true;
        }
        for (int i = 0; i < Math.max(columns, 9); i++) {
            String value = DATA_FORMATTER.formatCellValue(row.getCell(i));
            if (value != null && !value.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private static String normalizeHeader(String header) {
        return header.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_/]+", " ");
    }

    private static String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static CellStyle headerStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private static CellStyle statusStyle(Workbook workbook, boolean failed) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(failed
                ? org.apache.poi.ss.usermodel.IndexedColors.DARK_RED.getIndex()
                : org.apache.poi.ss.usermodel.IndexedColors.DARK_GREEN.getIndex());
        style.setFont(font);
        return style;
    }
}
