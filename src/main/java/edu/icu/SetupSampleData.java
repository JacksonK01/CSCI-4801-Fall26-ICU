package edu.icu;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class SetupSampleData {
    public static void main(String[] args) throws IOException {
        Path usbDir = Paths.get("sample_usb");
        Path captureDir = Paths.get("sample_captures");
        Files.createDirectories(usbDir);
        Files.createDirectories(captureDir);

        String[][] students = {
            {"1001", "Alice",   "Smith",    "alice.smith@university.edu",    "CS101-A"},
            {"1002", "Bob",     "Smith",    "bob.smith@university.edu",      "CS101-B"},
            {"1003", "Charlie", "Brown",    "charlie.brown@university.edu",  "CS101-A"},
            {"1004", "Diana",   "Prince",   "diana.prince@university.edu",   "CS101-B"},
            {"1005", "Evan",    "Wright",   "evan.wright@university.edu",    "CS101-A"},
            {"1006", "Fiona",   "Gallagher","fiona.g@university.edu",        "CS101-C"},
            {"1007", "George",  "Miller",   "george.miller@university.edu",  "CS101-B"},
            {"1008", "Hannah",  "Abbott",   "hannah.abbott@university.edu",  "CS101-C"},
            {"1009", "Ian",     "Malcolm",  "ian.malcolm@university.edu",    "CS101-A"},
            {"1010", "Julia",   "Roberts",  "julia.roberts@university.edu",  "CS101-B"},
            {"1011", "Kevin",   "Malone",   "kevin.malone@university.edu",   "CS101-C"},
            {"1012", "Alice",   "Johnson",  "alice.johnson@university.edu",  "CS101-B"}
        };

        Color[] palette = {
            new Color(70, 130, 180),
            new Color(60, 179, 113),
            new Color(218, 165, 32),
            new Color(123, 104, 238),
            new Color(205, 92, 92),
            new Color(72, 209, 204),
            new Color(199, 21, 133),
            new Color(255, 140, 0),
            new Color(46, 139, 87),
            new Color(106, 90, 205),
            new Color(178, 34, 34),
            new Color(0, 139, 139)
        };

        Path zipPath = usbDir.resolve("roster.zip");
        StringBuilder csvBuilder = new StringBuilder();
        csvBuilder.append("student_id,first_name,last_name,email,section\n");

        byte[][] refImages = new byte[students.length][];

        for (int i = 0; i < students.length; i++) {
            String[] s = students[i];
            csvBuilder.append(String.join(",", s)).append("\n");
            String label = s[1] + " " + s[2] + " (" + s[0] + ")";
            refImages[i] = createSampleJpeg(label, palette[i % palette.length]);
        }

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipPath.toFile()))) {
            zos.putNextEntry(new ZipEntry("roster.csv"));
            zos.write(csvBuilder.toString().getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            for (int i = 0; i < students.length; i++) {
                addBytesToZip(zos, "photos/" + students[i][0] + ".jpg", refImages[i]);
            }
        }

        for (int i = 0; i < students.length; i++) {
            String fileName = String.format("%s_%s_match.jpg", students[i][0], students[i][1].toLowerCase());
            Files.write(captureDir.resolve(fileName), refImages[i]);
        }

        byte[] imposter1 = createSampleJpeg("UNKNOWN PERSON (9998)", new Color(220, 20, 60));
        byte[] imposter2 = createSampleJpeg("UNKNOWN PERSON (9999)", new Color(40, 40, 40));
        Files.write(captureDir.resolve("bob_imposter.jpg"), imposter1);
        Files.write(captureDir.resolve("unknown_imposter.jpg"), imposter2);

        System.out.println("Generated sample roster ZIP (" + students.length + " students + photos): " + zipPath.toAbsolutePath());
        System.out.println("Generated " + (students.length + 2) + " viewable JPEG test images in: " + captureDir.toAbsolutePath());
    }

    private static byte[] createSampleJpeg(String label, Color bgColor) throws IOException {
        BufferedImage img = new BufferedImage(320, 240, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(bgColor);
        g.fillRect(0, 0, 320, 240);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString(label, 25, 125);
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    private static void addBytesToZip(ZipOutputStream zos, String entryName, byte[] data) throws IOException {
        zos.putNextEntry(new ZipEntry(entryName));
        zos.write(data);
        zos.closeEntry();
    }
}
