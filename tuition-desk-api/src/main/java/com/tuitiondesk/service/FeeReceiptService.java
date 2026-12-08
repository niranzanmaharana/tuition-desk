package com.tuitiondesk.service;

import com.tuitiondesk.entity.Enrollment;
import com.tuitiondesk.entity.FeePayment;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.EnrollmentRepository;
import com.tuitiondesk.repository.FeePaymentRepository;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.entity.Tenant;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class FeeReceiptService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final FeePaymentRepository feePaymentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LogoStorageService logoStorageService;
    private final EntitlementService entitlementService;

    public FeeReceiptService(
            FeePaymentRepository feePaymentRepository,
            EnrollmentRepository enrollmentRepository,
            LogoStorageService logoStorageService,
            EntitlementService entitlementService) {
        this.feePaymentRepository = feePaymentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.logoStorageService = logoStorageService;
        this.entitlementService = entitlementService;
    }

    public byte[] generateReceiptPdf(Long paymentId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECEIPT, false);
        Long tenantId = TenantContext.requireTenantId();
        FeePayment payment = feePaymentRepository.findByIdAndTenantId(paymentId, tenantId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        Enrollment enrollment = enrollmentRepository
                .findFirstByTenantIdAndStudentIdAndStatusOrderByEnrolledDateDesc(
                        tenantId, payment.getStudent().getId(), "ACTIVE")
                .orElse(null);

        try {
            return buildPdf(payment, enrollment);
        } catch (DocumentException ex) {
            throw new RuntimeException("Could not generate receipt PDF", ex);
        }
    }

    public String receiptFileName(Long paymentId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECEIPT, false);
        Long tenantId = TenantContext.requireTenantId();
        FeePayment payment = feePaymentRepository.findByIdAndTenantId(paymentId, tenantId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
        String receipt = payment.getReceiptNumber() != null
                ? payment.getReceiptNumber().replaceAll("[^A-Za-z0-9._-]", "_")
                : String.valueOf(payment.getId());
        return "receipt-" + receipt + ".pdf";
    }

    private byte[] buildPdf(FeePayment payment, Enrollment enrollment) throws DocumentException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 48, 48, 52, 48);
        PdfWriter.getInstance(document, out);
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(33, 37, 41));
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(108, 117, 125));
        Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(33, 37, 41));
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 11, new Color(33, 37, 41));
        Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(108, 117, 125));
        Font accentFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new Color(59, 125, 221));

        Tenant tenant = payment.getTenant();
        String tenantName = tenant != null ? tenant.getName() : "TuitionDesk";

        if (tenant != null && tenant.hasLogo()) {
            try {
                Image logo = Image.getInstance(logoStorageService.readLogoBytes(tenant));
                logo.scaleToFit(96f, 64f);
                logo.setAlignment(Element.ALIGN_LEFT);
                document.add(logo);
            } catch (Exception ignored) {
                // Fall through to text-only brand if image file is missing/invalid.
            }
        }

        Paragraph brand = new Paragraph(tenantName, titleFont);
        brand.setAlignment(Element.ALIGN_LEFT);
        brand.setSpacingBefore(6f);
        document.add(brand);

        if (tenant != null) {
            StringBuilder contactLine = new StringBuilder();
            if (tenant.getAddress() != null && !tenant.getAddress().isBlank()) {
                contactLine.append(tenant.getAddress().trim());
            }
            if (tenant.getCity() != null && !tenant.getCity().isBlank()) {
                if (!contactLine.isEmpty()) {
                    contactLine.append(", ");
                }
                contactLine.append(tenant.getCity().trim());
            }
            if (!contactLine.isEmpty()) {
                Paragraph address = new Paragraph(contactLine.toString(), mutedFont);
                address.setSpacingBefore(2f);
                document.add(address);
            }
            StringBuilder reach = new StringBuilder();
            if (tenant.getContactNumber() != null && !tenant.getContactNumber().isBlank()) {
                reach.append(tenant.getContactNumber().trim());
            }
            if (tenant.getEmail() != null && !tenant.getEmail().isBlank()) {
                if (!reach.isEmpty()) {
                    reach.append(" · ");
                }
                reach.append(tenant.getEmail().trim());
            }
            if (tenant.getWebsite() != null && !tenant.getWebsite().isBlank()) {
                if (!reach.isEmpty()) {
                    reach.append(" · ");
                }
                reach.append(tenant.getWebsite().trim());
            }
            if (!reach.isEmpty()) {
                Paragraph reachLine = new Paragraph(reach.toString(), mutedFont);
                reachLine.setSpacingBefore(2f);
                document.add(reachLine);
            }
        }

        Paragraph subtitle = new Paragraph("Fee payment receipt", mutedFont);
        subtitle.setSpacingBefore(8f);
        subtitle.setSpacingAfter(14f);
        document.add(subtitle);

        Paragraph receiptHeading = new Paragraph(
                payment.getReceiptNumber() != null ? payment.getReceiptNumber() : ("#" + payment.getId()),
                accentFont);
        receiptHeading.setSpacingAfter(18f);
        document.add(receiptHeading);

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{1.15f, 2f});
        table.setSpacingAfter(16f);

        addRow(table, "Student", payment.getStudent() != null ? payment.getStudent().getFullName() : "—", labelFont, valueFont);
        if (enrollment != null && enrollment.getCourse() != null) {
            addRow(table, "Course", enrollment.getCourse().getName(), labelFont, bodyFont);
        }
        if (enrollment != null && enrollment.getBatch() != null) {
            addRow(table, "Batch", enrollment.getBatch().getName(), labelFont, bodyFont);
        }
        addRow(table, "Payment date", formatDate(payment.getPaymentDate()), labelFont, bodyFont);
        addRow(table, "Fee month", formatMonth(payment.getPaymentMonth()), labelFont, bodyFont);
        addRow(table, "Payment method", formatMethod(payment.getPaymentMethod()), labelFont, bodyFont);
        addRow(table, "Amount paid", formatAmount(payment.getAmountPaid()), labelFont, valueFont);
        if (payment.getNotes() != null && !payment.getNotes().isBlank()) {
            addRow(table, "Notes", payment.getNotes().trim(), labelFont, bodyFont);
        }
        document.add(table);

        Paragraph thanks = new Paragraph(
                "Thank you for your payment. Please keep this receipt for your records.",
                mutedFont);
        thanks.setSpacingBefore(8f);
        document.add(thanks);

        Paragraph footer = new Paragraph(
                "Generated on " + LocalDate.now().format(DATE_FMT) + " · " + tenantName,
                mutedFont);
        footer.setSpacingBefore(24f);
        document.add(footer);

        document.close();
        return out.toByteArray();
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBorderColor(new Color(222, 226, 230));
        labelCell.setPadding(8f);
        labelCell.setBackgroundColor(new Color(248, 249, 250));

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "—", valueFont));
        valueCell.setBorderColor(new Color(222, 226, 230));
        valueCell.setPadding(8f);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_FMT) : "—";
    }

    private String formatMonth(String paymentMonth) {
        if (paymentMonth == null || paymentMonth.isBlank()) {
            return "—";
        }
        try {
            YearMonth ym = YearMonth.parse(paymentMonth.trim());
            return ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + ym.getYear();
        } catch (Exception ex) {
            return paymentMonth;
        }
    }

    private String formatMethod(String method) {
        if (method == null || method.isBlank()) {
            return "—";
        }
        return switch (method.trim().toUpperCase(Locale.ROOT)) {
            case "CASH" -> "Cash";
            case "ONLINE" -> "Online";
            case "BANK_TRANSFER" -> "Bank transfer";
            default -> method;
        };
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "₹0.00";
        }
        return "₹" + amount.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
