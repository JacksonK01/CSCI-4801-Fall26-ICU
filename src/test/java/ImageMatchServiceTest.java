import edu.icu.service.ImageMatchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImageMatchServiceTest {
    @TempDir
    private Path path;
    private ImageMatchService service;

    @Test
    void identicalImagesScoreOne() {
        service = new ImageMatchService();
        Path image = solidJpeg("image.jpg", Color.RED);
        double score = service.computeSimilarityScore(image.toString(), image.toString());
        assertEquals(1.0, score, 0.0001);
        assertTrue(service.isMatchPassed(score));
    }

    @Test
    void differentImagesScoreLow() {
        service = new ImageMatchService();
        Path red = solidJpeg("red.jpg", Color.RED);
        Path blue = solidJpeg("blue.jpg", Color.BLUE);
        double score = service.computeSimilarityScore(red.toString(), blue.toString());
        assertFalse(service.isMatchPassed(score));
    }

    @Test
    void scoreAtThresholdPasses() {
        service = new ImageMatchService();
        assertTrue(service.isMatchPassed(0.75));
    }

    @Test
    void scoresJustBelowThresholdDoNotPass() {
        service = new ImageMatchService();
        // Easy way to get 0.746% accuracy.
        byte[] ref = new byte[1000];
        byte[] live = new byte[1000];
        for (int i = 0; i < 1000; i++) {
            ref[i] = (byte) (i % 100 + 1);
            live[i] = (i < 746) ? ref[i] : (byte) (ref[i] + 50);
        }

        Path path1;
        Path path2;
        try {
            path1 = Files.write(path.resolve("ref.jpg"), ref);
            path2 = Files.write(path.resolve("live.jpg"), live);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        double score = service.computeSimilarityScore(path1.toString(), path2.toString());
        assertFalse(service.isMatchPassed(score));
    }

    private Path solidJpeg(String name, Color color) {
        service = new ImageMatchService();
        BufferedImage img = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 100, 100);
        g.dispose();
        Path p = path.resolve(name);

        try {
            ImageIO.write(img, "jpg", p.toFile());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return p;
    }
}