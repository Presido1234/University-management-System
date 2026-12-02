package uni;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Writes refined, professional PDF receipts and documents. */
public final class PdfDocuments {

    private PdfDocuments() {
    }

    /**
     * Writes a polished fee payment receipt to the desktop.
     *
     * @param fileName   output file name
     * @param receiptNo  receipt number
     * @param studentId  student ID
     * @param studentName student full name
     * @param level      student level
     * @param amount     amount paid (formatted string, e.g. "75,000.00")
     * @param method     payment method
     * @param date       payment date
     * @param receivedBy who recorded the payment
     * @return path to the written PDF
     * @throws IOException if the file cannot be written
     */
    public static Path writeReceipt(String fileName, String receiptNo, String studentId,
            String studentName, int level, String amount, String method, String date,
            String receivedBy) throws IOException {
        Path dir = desktopDirectory();
        // Ensure the output directory exists before writing.
        if (!Files.isDirectory(dir)) {
            Files.createDirectories(dir);
        }
        Path file = dir.resolve(fileName);

        String generated = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));

        ByteArrayOutputStream content = new ByteArrayOutputStream();

        // ---------- Page setup ----------
        // Outer border
        pdf(content, "50 50 m 545 50 l 545 792 l 50 792 l h S\n");
        pdf(content, "1.2 w\n");

        // ---------- Header bar ----------
        pdf(content, "0.145 0.325 0.176 rg\n"); // PRIMARY green fill
        pdf(content, "50 712 m 545 712 l 545 792 l 50 792 l h f\n");
        pdf(content, "0 w\n");

        // Institution name (white, bold)
        pdf(content, "1 1 1 RG\n");
        pdf(content, "/F1 20 Tf\n");
        pdf(content, "70 760 Td (UNIVERSITY MANAGEMENT SYSTEM) Tj\n");
        pdf(content, "/F2 13 Tf\n");
        pdf(content, "0 -24 Td (Payment Receipt) Tj\n");

        // Receipt number badge (white on green)
        String badge = "RECEIPT NO: " + receiptNo;
        float badgeWidth = 8f * badge.length(); // rough width
        pdf(content, "1 1 1 rg\n");
        pdf(content, String.format("%.0f 728 m %.0f 728 l %.0f 752 l %.0f 752 l h f\n",
                470 - badgeWidth, 470 - badgeWidth, 470, 470));
        pdf(content, String.format("/F2 10 Tf\n%.0f 736 Td (%s) Tj\n",
                475 - badgeWidth, escape(badge)));

        // ---------- Divider ----------
        pdf(content, "0.5 w\n0.8 0.8 0.8 RG\n50 704 m 545 704 l S\n");
        pdf(content, "1 w\n");

        // ---------- Receipt info block (left) ----------
        pdf(content, "0 0 0 rg\n/F2 11 Tf\n");
        float y = 684;
        pdf(content, String.format("70 %.0f Td (Receipt Details) Tj\n", y));
        pdf(content, "/F3 10 Tf\n");
        y -= 20;
        pdf(content, String.format("70 %.0f Td (Student ID: %s) Tj\n", y, escape(studentId)));
        y -= 18;
        pdf(content, String.format("70 %.0f Td (Student Name: %s) Tj\n", y, escape(studentName)));
        y -= 18;
        pdf(content, String.format("70 %.0f Td (Level: %d) Tj\n", y, level));
        y -= 18;
        pdf(content, String.format("70 %.0f Td (Payment Date: %s) Tj\n", y, escape(date)));
        y -= 18;
        pdf(content, String.format("70 %.0f Td (Payment Method: %s) Tj\n", y, escape(method)));
        y -= 18;
        pdf(content, String.format("70 %.0f Td (Received By: %s) Tj\n", y, escape(receivedBy)));

        // ---------- Amount block (right) ----------
        float amountY = 684;
        pdf(content, "/F1 14 Tf\n");
        pdf(content, "0.145 0.325 0.176 rg\n");
        pdf(content, String.format("380 %.0f Td (Amount Paid) Tj\n", amountY));
        pdf(content, "/F1 22 Tf\n");
        pdf(content, "0 0 0 rg\n");
        pdf(content, String.format("380 %.0f Td (NGN %s) Tj\n", amountY - 22, escape(amount)));

        // ---------- Totals divider ----------
        float totalsY = amountY - 56;
        pdf(content, "0.5 w\n0.8 0.8 0.8 RG\n70 %.0f m 525 %.0f l S\n", totalsY - 6, totalsY - 6);

        // ---------- Total ----------
        pdf(content, "/F1 12 Tf\n0 0 0 rg\n");
        pdf(content, String.format("70 %.0f Td (Total Payable) Tj\n", totalsY - 20));
        pdf(content, String.format("380 %.0f Td (NGN %s) Tj\n", totalsY - 20, escape(amount)));
        pdf(content, String.format("70 %.0f Td (Balance: NGN 0.00) Tj\n", totalsY - 38));

        // ---------- Footer ----------
        float footerY = totalsY - 70;
        pdf(content, "0.5 w\n0.8 0.8 0.8 RG\n50 %.0f m 545 %.0f l S\n", footerY, footerY);
        pdf(content, "/F2 9 Tf\n0.4 0.4 0.4 rg\n");
        pdf(content, String.format("70 %.0f Td (Generated on: %s) Tj\n", footerY - 16, escape(generated)));
        pdf(content, String.format("70 %.0f Td (This is a computer-generated receipt. No signature required.) Tj\n", footerY - 32));
        pdf(content, String.format("70 %.0f Td (Thank you for your payment.) Tj\n", footerY - 48));

        // ---------- Signature line ----------
        pdf(content, "0.8 0.8 0.8 RG\n");
        pdf(content, String.format("380 %.0f m 525 %.0f l S\n", footerY - 64, footerY - 64));
        pdf(content, "/F2 9 Tf\n");
        pdf(content, String.format("380 %.0f Td (Authorized Signatory) Tj\n", footerY - 76));

        byte[] contentBytes = content.toByteArray();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        write(out, "%PDF-1.4\n");
        obj(out, offsets, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        obj(out, offsets, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");
        obj(out, offsets, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Resources << /Font << /F1 4 0 R /F2 5 0 R /F3 6 0 R >> >> /Contents 7 0 R >>\nendobj\n");
        obj(out, offsets, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");
        obj(out, offsets, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");
        obj(out, offsets, "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        ByteArrayOutputStream streamObj = new ByteArrayOutputStream();
        write(streamObj, "7 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        streamObj.write(contentBytes);
        write(streamObj, "\nendstream\nendobj\n");
        offsets.add(out.size());
        out.write(streamObj.toByteArray());

        int xref = out.size();
        write(out, "xref\n0 " + (offsets.size() + 1) + "\n");
        write(out, "0000000000 65535 f \n");
        for (int offset : offsets) {
            write(out, String.format("%010d 00000 n \n", offset));
        }
        write(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\n");
        write(out, "startxref\n" + xref + "\n%%EOF\n");

        Files.write(file, out.toByteArray());
        return file;
    }

    /** Writes a simple text document (legacy helper). */
    public static Path writeToDesktop(String fileName, String title, List<String> lines) throws IOException {
        Path dir = desktopDirectory();
        if (!Files.isDirectory(dir)) {
            Files.createDirectories(dir);
        }
        Path file = dir.resolve(fileName);

        StringBuilder content = new StringBuilder();
        content.append("0.8 w\n60 790 m 535 790 l S\n");
        content.append("BT\n/F1 20 Tf\n60 800 Td\n(").append(escape(title)).append(") Tj\n");
        content.append("/F2 11 Tf\n0 -30 Td\n");
        int lineIndex = 0;
        for (String line : lines) {
            if (lineIndex > 0) {
                content.append("0 -20 Td\n");
            }
            content.append("(").append(escape(line)).append(") Tj\n");
            lineIndex++;
        }
        content.append("ET\n");

        byte[] contentBytes = content.toString().getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        write(out, "%PDF-1.4\n");
        obj(out, offsets, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        obj(out, offsets, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");
        obj(out, offsets, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n");
        obj(out, offsets, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");
        obj(out, offsets, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        ByteArrayOutputStream streamObj = new ByteArrayOutputStream();
        write(streamObj, "6 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        streamObj.write(contentBytes);
        write(streamObj, "\nendstream\nendobj\n");
        offsets.add(out.size());
        out.write(streamObj.toByteArray());

        int xref = out.size();
        write(out, "xref\n0 " + (offsets.size() + 1) + "\n");
        write(out, "0000000000 65535 f \n");
        for (int offset : offsets) {
            write(out, String.format("%010d 00000 n \n", offset));
        }
        write(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\n");
        write(out, "startxref\n" + xref + "\n%%EOF\n");

        Files.write(file, out.toByteArray());
        return file;
    }

    private static void obj(ByteArrayOutputStream out, List<Integer> offsets, String body) {
        offsets.add(out.size());
        write(out, body);
    }

    private static void write(ByteArrayOutputStream out, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.ISO_8859_1);
        out.write(bytes, 0, bytes.length);
    }

    private static void pdf(ByteArrayOutputStream out, String value) {
        write(out, value);
    }

    private static void pdf(ByteArrayOutputStream out, String format, Object... args) {
        write(out, String.format(format, args));
    }

    private static Path desktopDirectory() {
        Path desktop = Paths.get(System.getProperty("user.home"), "Desktop");
        if (Files.isDirectory(desktop) && Files.isWritable(desktop)) {
            return desktop;
        }
        return Paths.get(System.getProperty("user.home"));
    }

    private static String escape(String text) {
        return text == null ? "" : text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }
}
