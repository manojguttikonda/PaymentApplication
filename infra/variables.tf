variable "db_url" {
  type        = string
  description = "SSM Database URL parameter value"
  default     = "jdbc:h2:mem:paymentsdb;MODE=Oracle"
}

variable "app_version" {
  type        = string
  description = "Application deployment version"
  default     = "1.0.0"
}

variable "environment" {
  type        = string
  description = "Target deployment environment"
  default     = "local"
}
