package org.example.service;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.*;
import software.amazon.awssdk.services.rekognition.model.Image;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import software.amazon.awssdk.services.rekognition.model.Label;


public class RekognitionService {

    private final RekognitionClient rekognition = RekognitionClient.create();
    private final S3Client s3 = S3Client.create();

    public void processImage(String bucket, String key) {

        String decodedKey = URLDecoder.decode(key, StandardCharsets.UTF_8);
        System.out.println("Processing: " + decodedKey);

        // 1. Call Rekognition and request bounding boxes via GENERAL_LABELS feature
        DetectLabelsRequest request = DetectLabelsRequest.builder()
                .image(Image.builder()
                        .s3Object(S3Object.builder()
                                .bucket(bucket)
                                .name(decodedKey)
                                .build())
                        .build())
                .maxLabels(10)
                .minConfidence(75F)
                .features(DetectLabelsFeatureName.GENERAL_LABELS)
                .build();

        DetectLabelsResponse response = rekognition.detectLabels(request);
        List<Label> labels = response.labels();

        labels.forEach(label ->
                System.out.println(decodedKey + " → " + label.name() + " : " + label.confidence())
        );

        // 2. Download original image from S3
        byte[] imageBytes = s3.getObject(
                GetObjectRequest.builder().bucket(bucket).key(decodedKey).build(),
                ResponseTransformer.toBytes()
        ).asByteArray();

        // 3. Draw bounding boxes on the image
        byte[] labeledImage = drawBoundingBoxes(imageBytes, labels);

        // 4. Save labeled image back to S3 under labeled/ prefix
        String outputKey = "labeled/" + decodedKey.replaceAll(".*/", "");
        s3.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(outputKey)
                        .contentType("image/jpeg")
                        .build(),
                RequestBody.fromBytes(labeledImage)
        );

        System.out.println("Labeled image saved to: " + outputKey);
    }

    private byte[] drawBoundingBoxes(byte[] imageBytes, List<Label> labels) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));

            // Resize if too large (speeds up processing)
            if (image.getWidth() > 1200) {
                int newWidth = 1200;
                int newHeight = (int) (image.getHeight() * (1200.0 / image.getWidth()));
                java.awt.Image scaled = image.getScaledInstance(
                        newWidth, newHeight, java.awt.Image.SCALE_SMOOTH);
                BufferedImage resized = new BufferedImage(
                        newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
                resized.getGraphics().drawImage(scaled, 0, 0, null);
                image = resized;
            }

            int imgWidth  = image.getWidth();
            int imgHeight = image.getHeight();

            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int fontSize = Math.max(12, imgWidth / 80);
            g.setFont(new Font("Arial", Font.BOLD, fontSize));
            FontMetrics fm = g.getFontMetrics();

            for (Label label : labels) {

                // Each label can have multiple instances
                for (Instance instance : label.instances()) {

                    BoundingBox box = instance.boundingBox();

                    // Rekognition returns values as fractions (0.0 - 1.0), convert to pixels
                    int x = (int) (box.left()   * imgWidth);
                    int y = (int) (box.top()    * imgHeight);
                    int w = (int) (box.width()  * imgWidth);
                    int h = (int) (box.height() * imgHeight);

                    // Draw red bounding box
                    g.setColor(Color.RED);
                    g.setStroke(new BasicStroke(2));
                    g.drawRect(x, y, w, h);

                    // Label text with confidence
                    String text = String.format("%s (%.2f%%)",
                            label.name(), instance.confidence());

                    int textWidth  = fm.stringWidth(text);
                    int textHeight = fm.getHeight();

                    // White background behind label text
                    g.setColor(new Color(255, 255, 255, 200));
                    g.fillRect(x, y - textHeight, textWidth + 6, textHeight + 2);

                    // Red label text
                    g.setColor(Color.RED);
                    g.drawString(text, x + 3, y - 3);
                }
            }

            g.dispose();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "jpg", out);
            return out.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to draw bounding boxes: " + e.getMessage(), e);
        }
    }
}