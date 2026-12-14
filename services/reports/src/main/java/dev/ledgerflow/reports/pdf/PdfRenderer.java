package dev.ledgerflow.reports.pdf;

import dev.ledgerflow.reports.config.ReportsProperties;
import dev.ledgerflow.reports.report.BalanzaReport;
import dev.ledgerflow.reports.report.DiarioReport;
import dev.ledgerflow.reports.report.Empresa;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

/** Renders report DTOs as PDF documents with Spanish headings. */
@Component
public class PdfRenderer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss z");
    private static final Color HEADER_BG = new Color(230, 230, 230);
    private static final Color GROUP_BG = new Color(245, 245, 245);

    private final Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
    private final Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private final Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
    private final Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

    private final ReportsProperties properties;
    private final Clock clock;

    public PdfRenderer(ReportsProperties properties) {
        this.properties = properties;
        this.clock = Clock.systemUTC();
    }

    public byte[] balanza(BalanzaReport report) {
        return render(document -> {
            header(document, "Balanza de Comprobación", report.empresa(), report.desde(), report.hasta());

            PdfPTable table = table(new float[] {1.4f, 4f, 1.8f, 1.8f, 1.8f});
            headerRow(table, 3, "Número", "Cuenta", "Cargos", "Abonos", "Saldo");
            for (BalanzaReport.Cuenta c : report.cuentas()) {
                table.addCell(text(c.numero(), cellFont));
                table.addCell(text(c.nombre(), cellFont));
                table.addCell(amount(c.cargosPeriodo(), cellFont));
                table.addCell(amount(c.abonosPeriodo(), cellFont));
                table.addCell(amount(c.saldo(), cellFont));
            }
            if (report.cuentas().isEmpty()) {
                table.addCell(spanning("Sin movimientos en el periodo", cellFont, 5, null));
            }
            BalanzaReport.Totales t = report.totales();
            table.addCell(spanning("Totales", headFont, 2, HEADER_BG));
            table.addCell(shaded(amount(t.cargosPeriodo(), headFont)));
            table.addCell(shaded(amount(t.abonosPeriodo(), headFont)));
            table.addCell(shaded(amount(t.saldo(), headFont)));
            document.add(table);
        });
    }

    public byte[] diario(DiarioReport report) {
        return render(document -> {
            header(document, "Libro Diario", report.empresa(), report.desde(), report.hasta());

            PdfPTable table = table(new float[] {1.4f, 3.2f, 3f, 1.6f, 1.6f});
            headerRow(table, 2, "Cuenta", "Nombre", "Concepto", "Cargo", "Abono");
            for (DiarioReport.Poliza p : report.polizas()) {
                String titulo = DATE.format(p.fecha()) + "   Póliza " + nullToEmpty(p.tipo()) + " #" + p.id()
                        + (p.descripcion() == null ? "" : "   " + p.descripcion());
                table.addCell(spanning(titulo, headFont, 5, GROUP_BG));
                for (DiarioReport.Linea l : p.lineas()) {
                    table.addCell(text(l.cuentaNumero(), cellFont));
                    table.addCell(text(l.cuentaNombre(), cellFont));
                    table.addCell(text(l.descripcion(), cellFont));
                    table.addCell(amount(l.cargo(), cellFont));
                    table.addCell(amount(l.abono(), cellFont));
                }
                table.addCell(spanning("Total póliza", cellFont, 3, null));
                table.addCell(amount(p.totalCargos(), cellFont));
                table.addCell(amount(p.totalAbonos(), cellFont));
            }
            if (report.polizas().isEmpty()) {
                table.addCell(spanning("Sin pólizas finalizadas en el periodo", cellFont, 5, null));
            }
            table.addCell(spanning("Totales", headFont, 3, HEADER_BG));
            table.addCell(shaded(amount(report.totales().cargos(), headFont)));
            table.addCell(shaded(amount(report.totales().abonos(), headFont)));
            document.add(table);
        });
    }

    @FunctionalInterface
    private interface Body {
        void write(Document document);
    }

    private byte[] render(Body body) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 36, 36, 36, 36);
        PdfWriter.getInstance(document, out);
        document.open();
        try {
            body.write(document);
        } finally {
            document.close();
        }
        return out.toByteArray();
    }

    private void header(Document document, String title, Empresa empresa, LocalDate desde, LocalDate hasta) {
        Paragraph heading = new Paragraph(title, titleFont);
        heading.setAlignment(Element.ALIGN_CENTER);
        document.add(heading);

        Paragraph company = new Paragraph(nullToEmpty(empresa.nombre()) + "   RFC: " + nullToEmpty(empresa.rfc()), subtitleFont);
        company.setAlignment(Element.ALIGN_CENTER);
        document.add(company);

        Paragraph period = new Paragraph("Periodo: del " + DATE.format(desde) + " al " + DATE.format(hasta), subtitleFont);
        period.setAlignment(Element.ALIGN_CENTER);
        document.add(period);

        Paragraph generated = new Paragraph("Generado: " + TIMESTAMP.format(ZonedDateTime.now(clock.withZone(properties.timezone()))), subtitleFont);
        generated.setAlignment(Element.ALIGN_CENTER);
        generated.setSpacingAfter(12);
        document.add(generated);
    }

    private PdfPTable table(float[] widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        return table;
    }

    /** Adds the column header row; the last {@code numericColumns} headers are right-aligned like their amounts. */
    private void headerRow(PdfPTable table, int numericColumns, String... labels) {
        for (int i = 0; i < labels.length; i++) {
            PdfPCell cell = new PdfPCell(new Phrase(labels[i], headFont));
            cell.setBackgroundColor(HEADER_BG);
            cell.setHorizontalAlignment(i >= labels.length - numericColumns ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            table.addCell(cell);
        }
    }

    private PdfPCell text(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(nullToEmpty(value), font));
        cell.setPadding(3);
        return cell;
    }

    private PdfPCell amount(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(formatAmount(value), font));
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell.setPadding(3);
        return cell;
    }

    private PdfPCell spanning(String value, Font font, int colspan, Color background) {
        PdfPCell cell = text(value, font);
        cell.setColspan(colspan);
        if (background != null) {
            cell.setBackgroundColor(background);
        }
        return cell;
    }

    private PdfPCell shaded(PdfPCell cell) {
        cell.setBackgroundColor(HEADER_BG);
        return cell;
    }

    /** Formats a 2-decimal string amount with thousands separators, e.g. "-1234.50" -> "-1,234.50". */
    static String formatAmount(String value) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return format.format(new BigDecimal(value == null ? "0" : value));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
