variable "aws_region" {
  description = "AWS region for the shared infrastructure."
  type        = string
  default     = "us-east-1"
}

variable "aws_profile" {
  description = "Optional local AWS CLI profile name for Terraform commands."
  type        = string
  default     = ""
}

variable "environment" {
  description = "Single environment name for this stack."
  type        = string
  default     = "dev"
}

variable "vpc_cidr" {
  description = "CIDR block for the Nomisma VPC."
  type        = string
  default     = "10.20.0.0/16"
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for public subnets."
  type        = list(string)
  default     = ["10.20.1.0/24", "10.20.2.0/24"]
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for private subnets that host Redis."
  type        = list(string)
  default     = ["10.20.11.0/24", "10.20.12.0/24"]
}

variable "redis_node_type" {
  description = "ElastiCache node type for the single Redis instance."
  type        = string
  default     = "cache.t4g.micro"
}

variable "redis_engine_version" {
  description = "Redis engine version for ElastiCache."
  type        = string
  default     = "7.1"
}

variable "redis_port" {
  description = "Port exposed by Redis."
  type        = number
  default     = 6379
}

variable "redis_allowed_cidr_blocks" {
  description = "Optional CIDR blocks that may connect to Redis in addition to the future app security group."
  type        = list(string)
  default     = []
}
