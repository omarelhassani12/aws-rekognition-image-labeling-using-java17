# AWS Rekognition Image Labeling

A serverless Java application that automatically detects and labels objects in images using AWS Rekognition. When an image is uploaded to S3, a Lambda function triggers, sends the image to Rekognition, draws bounding boxes around detected objects, and saves the labeled result back to S3.

---

## How it works

1. You upload an image to an S3 bucket
2. S3 triggers a Lambda function (`ImageHandler`)
3. Lambda calls AWS Rekognition to detect labels (up to 10, with at least 75% confidence)
4. The service draws red bounding boxes and confidence scores directly on the image
5. The labeled image is saved back to S3 under the `labeled/` prefix

---

## Project Structure

```
src/
└── main/java/org/example/
    ├── handler/
    │   └── ImageHandler.java       # Lambda entry point — handles S3 events
    └── service/
        └── RekognitionService.java # Core logic — calls Rekognition, draws boxes, uploads result
```

---

## Prerequisites

- Java 17+
- Maven
- An AWS account with permissions for: `S3`, `Rekognition`, `Lambda`
- An S3 bucket configured to trigger the Lambda on `ObjectCreated` events

---

## Setup

**1. Clone the repo**
```bash
git clone https://github.com/your-username/aws-rekognition-image-labeling.git
cd aws-rekognition-image-labeling
```

**2. Build the JAR**
```bash
mvn clean package
```

**3. Deploy to Lambda**

- Runtime: Java 17
- Handler: `org.example.handler.ImageHandler::handleRequest`
- Trigger: S3 bucket — Event type: `PUT` / `ObjectCreated`
- IAM role needs: `AmazonRekognitionReadOnlyAccess`, `AmazonS3FullAccess`

**4. Upload an image to your S3 bucket and check the `labeled/` folder for the result.**

---

## Dependencies

```xml
<dependencies>
    <dependency>
        <groupId>software.amazon.awssdk</groupId>
        <artifactId>rekognition</artifactId>
    </dependency>
    <dependency>
        <groupId>software.amazon.awssdk</groupId>
        <artifactId>s3</artifactId>
    </dependency>
    <dependency>
        <groupId>com.amazonaws</groupId>
        <artifactId>aws-lambda-java-core</artifactId>
        <version>1.2.3</version>
    </dependency>
    <dependency>
        <groupId>com.amazonaws</groupId>
        <artifactId>aws-lambda-java-events</artifactId>
        <version>3.11.3</version>
    </dependency>
</dependencies>
```

---

## Example Output

When an image is processed, you'll see logs like:

```
Processing: street.jpg
street.jpg → Car : 98.3
street.jpg → Person : 92.1
street.jpg → Traffic Light : 87.6
Labeled image saved to: labeled/street.jpg
```

The output image will have red bounding boxes drawn around each detected instance, with the label name and confidence score displayed above each box.

---

## Built with

- Java 17
- AWS Lambda
- AWS Rekognition
- AWS S3
- AWS SDK for Java v2

---

## Certificate

This project was built as part of the **AWS Technical Essentials** training, completed April 2026.
