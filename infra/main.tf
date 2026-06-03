resource "aws_ecs_cluster" "api_cluster" {
  name = "banking-payment-cluster"

  tags = {
    Environment = var.environment
    Version     = var.app_version
  }
}

resource "aws_s3_bucket" "static_web" {
  bucket        = "apex-banking-static-web"
  force_destroy = true

  tags = {
    Environment = var.environment
    Version     = var.app_version
  }
}

resource "aws_ssm_parameter" "db_url" {
  name  = "/banking/database/url"
  type  = "String"
  value = var.db_url

  tags = {
    Environment = var.environment
    Version     = var.app_version
  }
}

output "ecs_cluster_name" {
  value = aws_ecs_cluster.api_cluster.name
}

output "s3_bucket_name" {
  value = aws_s3_bucket.static_web.id
}

output "ssm_parameter_name" {
  value = aws_ssm_parameter.db_url.name
}
