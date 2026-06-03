variable "aws_region" {
  type        = string
  description = "The AWS region to deploy to (simulated)"
  default     = "us-east-1"
}

variable "localstack_endpoint" {
  type        = string
  description = "The endpoint URL for local LocalStack simulator"
  default     = "http://localhost:4566"
}

variable "bucket_name" {
  type        = string
  description = "The name of the S3 bucket to create for payment receipts"
  default     = "banking-payment-receipts"
}

variable "queue_name" {
  type        = string
  description = "The name of the SQS queue to create for transaction events"
  default     = "payment-notifications"
}
