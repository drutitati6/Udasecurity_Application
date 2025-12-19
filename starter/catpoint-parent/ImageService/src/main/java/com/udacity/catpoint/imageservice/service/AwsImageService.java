package com.udacity.catpoint.imageservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.*;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Properties;
import java.util.stream.Collectors;

public class AwsImageService {

    private static final Logger logger =
            LoggerFactory.getLogger(AwsImageService.class);

    private static RekognitionClient client;

    public AwsImageService() {
        Properties configuration = new Properties();

        try (InputStream input =
                     AwsImageService.class
                             .getClassLoader()
                             .getResourceAsStream("config.properties")) {

            if (input == null) {
                logger.error("AWS configuration file not found");
                return;
            }
            configuration.load(input);

        } catch (Exception e) {
            logger.error("Failed to load AWS configuration", e);
            return;
        }

        String id = configuration.getProperty("aws.id");
        String secret = configuration.getProperty("aws.secret");
        String region = configuration.getProperty("aws.region");

        AwsBasicCredentials credentials =
                AwsBasicCredentials.create(id, secret);

        client = RekognitionClient.builder()
                .credentialsProvider(
                        StaticCredentialsProvider.create(credentials))
                .region(Region.of(region))
                .build();
    }

    public boolean imageContainsCat(BufferedImage bufferedImage,
                                    float confidenceThreshold) {

        Image rekognitionImage;

        try {
            ByteArrayOutputStream outputStream =
                    new ByteArrayOutputStream();
            ImageIO.write(bufferedImage, "jpg", outputStream);

            rekognitionImage = Image.builder()
                    .bytes(SdkBytes.fromByteArray(
                            outputStream.toByteArray()))
                    .build();

        } catch (Exception ex) {
            logger.error("Image processing failed", ex);
            return false;
        }

        DetectLabelsRequest request =
                DetectLabelsRequest.builder()
                        .image(rekognitionImage)
                        .minConfidence(confidenceThreshold)
                        .build();

        DetectLabelsResponse response =
                client.detectLabels(request);

        printDetectedLabels(response);

        return response.labels()
                .stream()
                .anyMatch(label ->
                        label.name()
                                .toLowerCase()
                                .contains("cat"));
    }

    private void printDetectedLabels(DetectLabelsResponse response) {
        String detected =
                response.labels()
                        .stream()
                        .map(l ->
                                l.name() +
                                        "(" +
                                        String.format("%.1f",
                                                l.confidence()) +
                                        "%)")
                        .collect(Collectors.joining(", "));

        logger.info(detected);
    }
}
