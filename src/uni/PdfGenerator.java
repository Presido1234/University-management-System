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

public final class PdfGenerator {

    private PdfGenerator() {
    }

    public static Path generateAdminLoginPdf() throws IOException {
        Path dir = desktopDirectory();
        Path file = dir.resolve("AdminLoginDetails.pdf");

        String username = Session.username == null ? "admin" : Session.username;
        String email = Session.email == null ? "admin@ums.local" : Session.email;
        String role = Session.role == null ? "admin" : Session.role;
        String password = Session.password == null ? "(not available)" : Session.password;
        String generated = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));

        String content = "0.8 w\n"
                + "60 740 m 535 740 l S\n"
                + "BT\n"
                + "/F1 24 Tf\n"
                + "60 780 Td\n"
                + "(" + escape("Admin Login Details") + ") Tj\n"
                + "/F2 12 Tf\n"
                + "0 -18 Td\n"
                + "(" + escape("University Management System") + ") Tj\n"
                + "0 -40 Td\n"
                + "(" + escape("Username: " + username) + ") Tj\n"
                + "0 -22 Td\n"
                + "(" + escape("Email: " + email) + ") Tj\n"
                + "0 -22 Td\n"
                + "(" + escape("Role: " + role) + ") Tj\n"
                + "0 -22 Td\n"
                + "(" + escape("Password: " + password) + ") Tj\n"
                + "0 -22 Td\n"
                + "(" + escape("Generated on: " + generated) + ") Tj\n"
                + "0 -40 Td\n"
                + "(" + escape("Keep this document private.") + ") Tj\n"
                + "ET\n";

        byte[] contentBytes = content.getBytes(StandardCharsets.ISO_8859_1);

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

    private static Path desktopDirectory() {
        Path desktop = Paths.get(System.getProperty("user.home"), "Desktop");
        if (Files.isDirectory(desktop) && Files.isWritable(desktop)) {
            return desktop;
        }
        return Paths.get(System.getProperty("user.home"));
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }
}
