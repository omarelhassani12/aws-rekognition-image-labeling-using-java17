package org.example.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.S3Event;
import org.example.service.RekognitionService;

public class ImageHandler implements RequestHandler<S3Event, String> {

    private final RekognitionService service = new RekognitionService();

    @Override
    public String handleRequest(S3Event event, Context context) {

        event.getRecords().forEach(record -> {
            String bucket = record.getS3().getBucket().getName();
            String key = record.getS3().getObject().getKey();

            service.processImage(bucket, key);
        });

        return "Images processed";
    }
}
