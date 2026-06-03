package com.banking.payment.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.CreateQueueRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class AwsService {

    private static final Logger log = LoggerFactory.getLogger(AwsService.class);

    private final S3Client s3Client;
    private final SqsClient sqsClient;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.sqs.queue-url}")
    private String queueUrl;

    @Value("${aws.sqs.queue-name}")
    private String queueName;

    public AwsService(S3Client s3Client, SqsClient sqsClient) {
        this.s3Client = s3Client;
        this.sqsClient = sqsClient;
    }

    @PostConstruct
    public void init() {
        bootstrapS3Bucket();
        bootstrapSqsQueue();
    }

    private void bootstrapS3Bucket() {
        try {
            try {
                s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
                log.info("S3 Bucket '{}' already exists.", bucketName);
            } catch (Exception e) {
                log.info("S3 Bucket '{}' does not exist. Creating it...", bucketName);
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
                log.info("Successfully created S3 Bucket '{}'.", bucketName);
            }
        } catch (Exception e) {
            log.error("Failed to bootstrap S3 Bucket '{}': {}", bucketName, e.getMessage());
        }
    }

    private void bootstrapSqsQueue() {
        try {
            try {
                sqsClient.getQueueUrl(GetQueueUrlRequest.builder().queueName(queueName).build());
                log.info("SQS Queue '{}' already exists.", queueName);
            } catch (Exception e) {
                log.info("SQS Queue '{}' does not exist. Creating it...", queueName);
                sqsClient.createQueue(CreateQueueRequest.builder().queueName(queueName).build());
                log.info("Successfully created SQS Queue '{}'.", queueName);
            }
        } catch (Exception e) {
            log.error("Failed to bootstrap SQS Queue '{}': {}", queueName, e.getMessage());
        }
    }

    public void publishPaymentEvent(String paymentId, String source, String dest, BigDecimal amount, String status) {
        try {
            String messageBody = String.format(
                    "{\"paymentId\":\"%s\",\"sourceAccount\":\"%s\",\"destinationAccount\":\"%s\",\"amount\":%s,\"status\":\"%s\",\"timestamp\":\"%s\"}",
                    paymentId, source, dest, amount.toString(), status, Instant.now().toString()
            );
            sqsClient.sendMessage(SendMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .messageBody(messageBody)
                    .build());
            log.info("Published SQS payment event notification for paymentId: {}", paymentId);
        } catch (Exception e) {
            log.error("Failed to publish SQS notification for paymentId {}: {}", paymentId, e.getMessage());
        }
    }

    public void uploadPaymentReceipt(String paymentId, String content) {
        try {
            String key = "receipt-" + paymentId + ".txt";
            s3Client.putObject(
                    software.amazon.awssdk.services.s3.model.PutObjectRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .contentType("text/plain")
                            .build(),
                    RequestBody.fromString(content)
            );
            log.info("Uploaded receipt for paymentId: {} to S3 bucket: {}", paymentId, bucketName);
        } catch (Exception e) {
            log.error("Failed to upload receipt for paymentId {}: {}", paymentId, e.getMessage());
        }
    }
}
