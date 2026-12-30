package com.sajjilha.importing;

import com.sajjilha.common.ApiException;
import com.sajjilha.importing.Drafts.CourseDraft;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Component
public class TesseractReader {
    private static final int MAX_SIDE = 6000;
    private static final int TIMEOUT_SECONDS = 40;

    // one image at a time, so the small free server does not run out of memory
    private final Semaphore oneAtATime = new Semaphore(1);
    private final TextParser parser = new TextParser();
    private final boolean installed = isInstalled();

    public boolean enabled() {
        return installed;
    }

    public List<CourseDraft> read(byte[] imageBytes) {
        BufferedImage image = decode(imageBytes);
        if (!acquire()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OCR_BUSY");
        }
        Path file = null;
        try {
            file = Files.createTempFile("sajjilha-ocr-", ".png");
            ImageIO.write(prepare(image), "png", file.toFile());
            return parser.parseText(runTesseract(file));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "OCR_FAILED");
        } finally {
            oneAtATime.release();
            deleteQuietly(file);
        }
    }

    private boolean acquire() {
        try {
            return oneAtATime.tryAcquire(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static BufferedImage decode(byte[] bytes) {
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException e) {
            image = null;
        }
        if (image == null) {
            throw ApiException.badRequest("IMPORT_UNSUPPORTED_FILE");
        }
        if (image.getWidth() > MAX_SIDE || image.getHeight() > MAX_SIDE) {
            throw ApiException.unprocessable("IMAGE_TOO_BIG");
        }
        return image;
    }

    private static BufferedImage prepare(BufferedImage image) {
        double scale = image.getWidth() < 1600 ? 2.0 : 1.0;
        int width = (int) (image.getWidth() * scale);
        int height = (int) (image.getHeight() * scale);
        BufferedImage gray = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(image, 0, 0, width, height, null);
        g.dispose();
        return gray;
    }

    private static String runTesseract(Path file) throws IOException {
        Process process = new ProcessBuilder("tesseract", file.toString(), "stdout", "-l", "ara+eng", "--psm", "4")
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        try {
            byte[] output = process.getInputStream().readAllBytes();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS) || process.exitValue() != 0) {
                process.destroyForcibly();
                throw new IOException("tesseract failed");
            }
            return new String(output, StandardCharsets.UTF_8);
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }

    private static boolean isInstalled() {
        try {
            Process process = new ProcessBuilder("tesseract", "--version").redirectErrorStream(true).start();
            process.getInputStream().readAllBytes();
            return process.waitFor(10, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static void deleteQuietly(Path file) {
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
                // the temp folder is cleaned on restart anyway
            }
        }
    }
}
