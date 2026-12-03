package uni;

import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

/** Prints a fee payment receipt to the system printer. */
public final class ReceiptPrinter {

    private ReceiptPrinter() {
    }

    /**
     * Shows the print dialog and prints a fee payment receipt.
     *
     * @param parent       owning component for the dialog
     * @param receiptNo    receipt number
     * @param studentId    student ID
     * @param studentName  student full name
     * @param level        student level
     * @param amount       amount paid (formatted string, e.g. "75,000.00")
     * @param method       payment method
     * @param date         payment date
     * @param receivedBy   who recorded the payment
     * @return true if the receipt was sent to the printer, false if cancelled
     * @throws PrinterException if printing fails or no printer is available
     */
    public static boolean print(Component parent, String receiptNo, String studentId,
            String studentName, int level, String amount, String method, String date,
            String receivedBy) throws PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Receipt " + nullToDash(receiptNo));
        job.setPrintable(new ReceiptPrintable(receiptNo, studentId, studentName, level,
                amount, method, date, receivedBy));
        if (!job.printDialog()) {
            return false;
        }
        job.print();
        return true;
    }

    private static String nullToDash(String value) {
        return value == null || value.trim().isEmpty() || value.trim().equals("-") ? "-" : value;
    }

    private static final class ReceiptPrintable implements Printable {

        private final String receiptNo;
        private final String studentId;
        private final String studentName;
        private final int level;
        private final String amount;
        private final String method;
        private final String date;
        private final String receivedBy;

        ReceiptPrintable(String receiptNo, String studentId, String studentName, int level,
                String amount, String method, String date, String receivedBy) {
            this.receiptNo = nullToDash(receiptNo);
            this.studentId = nullToDash(studentId);
            this.studentName = nullToDash(studentName);
            this.level = level;
            this.amount = nullToDash(amount);
            this.method = nullToDash(method);
            this.date = nullToDash(date);
            this.receivedBy = nullToDash(receivedBy);
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
                double width = pageFormat.getImageableWidth();

                int y = 24;
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
                g2.drawString("UNIVERSITY MANAGEMENT SYSTEM", 24, y);
                y += 22;
                g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
                g2.drawString("Payment Receipt", 24, y);
                y += 10;
                g2.drawLine(24, y, (int) width - 24, y);
                y += 24;

                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
                g2.drawString("RECEIPT NO: " + receiptNo, 24, y);
                y += 22;

                g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
                y = row(g2, y, "Student ID", studentId);
                y = row(g2, y, "Student Name", studentName);
                y = row(g2, y, "Level", String.valueOf(level));
                y = row(g2, y, "Payment Date", date);
                y = row(g2, y, "Payment Method", method);
                y = row(g2, y, "Received By", receivedBy);
                y += 4;
                g2.drawLine(24, y, (int) width - 24, y);
                y += 22;

                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
                g2.drawString("Total Payable", 24, y);
                g2.drawString("NGN " + amount, (int) width - 24 - g2.getFontMetrics().stringWidth("NGN " + amount), y);
                y += 18;
                g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
                g2.drawString("Amount Paid", 24, y);
                g2.drawString("NGN " + amount, (int) width - 24 - g2.getFontMetrics().stringWidth("NGN " + amount), y);
                y += 18;
                g2.drawString("Balance", 24, y);
                g2.drawString("NGN 0.00", (int) width - 24 - g2.getFontMetrics().stringWidth("NGN 0.00"), y);
                y += 14;
                g2.drawLine(24, y, (int) width - 24, y);
                y += 22;

                g2.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 9));
                g2.drawString("This is a computer-generated receipt. No signature required.", 24, y);
                y += 14;
                g2.drawString("Thank you for your payment.", 24, y);
            } finally {
                g2.dispose();
            }
            return PAGE_EXISTS;
        }

        private int row(Graphics2D g2, int y, String label, String value) {
            g2.drawString(label + ": " + value, 24, y);
            return y + 18;
        }
    }
}
