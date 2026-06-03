resource "aws_s3_bucket" "receipts" {
  bucket        = var.bucket_name
  force_destroy = true # Convenient for local environment teardown
}

resource "aws_sqs_queue" "notifications" {
  name                      = var.queue_name
  message_retention_seconds = 86400
  receive_wait_time_seconds = 10
}

output "s3_bucket_arn" {
  value       = aws_s3_bucket.receipts.arn
  description = "The ARN of the receipt storage bucket"
}

output "sqs_queue_url" {
  value       = aws_sqs_queue.notifications.url
  description = "The URL of the payment notification queue"
}
