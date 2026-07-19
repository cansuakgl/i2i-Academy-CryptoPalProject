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

variable "backend_instance_type" {
  description = "EC2 instance type for the private backend host."
  type        = string
  default     = "t3.small"
}

variable "backend_image_tag" {
  description = "Container image tag the EC2 backend should pull from ECR."
  type        = string
  default     = "latest"
}

variable "backend_app_port" {
  description = "Application port exposed by the Spring backend container."
  type        = number
  default     = 8080
}

variable "backend_host_port" {
  description = "Host port bound on the EC2 instance for the backend container."
  type        = number
  default     = 8080
}

variable "backend_health_check_path" {
  description = "HTTP path used by the ALB target group health check."
  type        = string
  default     = "/swagger-ui/index.html"
}

variable "postgres_instance_class" {
  description = "RDS instance class for PostgreSQL."
  type        = string
  default     = "db.t4g.micro"
}

variable "postgres_engine_version" {
  description = "PostgreSQL engine version for RDS."
  type        = string
  default     = "17.4"
}

variable "postgres_allocated_storage" {
  description = "Allocated storage in GiB for the PostgreSQL instance."
  type        = number
  default     = 20
}

variable "postgres_db_name" {
  description = "Initial database name for the application."
  type        = string
  default     = "nomisma"
}

variable "postgres_username" {
  description = "Master username for the PostgreSQL instance."
  type        = string
  default     = "nomisma"
}

variable "postgres_port" {
  description = "Port exposed by PostgreSQL."
  type        = number
  default     = 5432
}

variable "coin_gecko_api_key" {
  description = "CoinGecko API key stored in Secrets Manager for backend runtime use."
  type        = string
  sensitive   = true
}

variable "llm_api_key" {
  description = "LLM API key stored in Secrets Manager for backend runtime use."
  type        = string
  sensitive   = true
}

variable "llm_model" {
  description = "Configured LLM model name passed to the backend container."
  type        = string
  default     = "gemini-3-flash-preview"
}

variable "llm_history_limit" {
  description = "Number of recent chat messages the backend should send to the LLM."
  type        = number
  default     = 12
}
