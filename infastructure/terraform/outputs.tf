output "vpc_id" {
  description = "VPC that hosts the first shared Nomisma environment."
  value       = aws_vpc.main.id
}

output "public_subnet_ids" {
  description = "Public subnets reserved for future EC2-facing infrastructure."
  value       = [for subnet in aws_subnet.public : subnet.id]
}

output "private_subnet_ids" {
  description = "Private subnets used by ElastiCache Redis."
  value       = [for subnet in aws_subnet.private : subnet.id]
}

output "app_security_group_id" {
  description = "Attach this security group to EC2 instances that need Redis access."
  value       = aws_security_group.app.id
}

output "alb_security_group_id" {
  description = "Security group attached to the backend public ALB."
  value       = aws_security_group.alb.id
}

output "redis_security_group_id" {
  description = "Security group protecting the Redis cluster."
  value       = aws_security_group.redis.id
}

output "database_security_group_id" {
  description = "Security group protecting the PostgreSQL database."
  value       = aws_security_group.database.id
}

output "redis_primary_endpoint" {
  description = "Primary Redis endpoint for application configuration."
  value       = aws_elasticache_replication_group.redis.primary_endpoint_address
}

output "redis_port" {
  description = "Port exposed by the Redis replication group."
  value       = aws_elasticache_replication_group.redis.port
}

output "redis_auth_token_secret_arn" {
  description = "Secrets Manager ARN storing the Redis auth token."
  value       = aws_secretsmanager_secret.redis_auth_token.arn
}

output "database_endpoint" {
  description = "RDS PostgreSQL endpoint."
  value       = aws_db_instance.postgres.address
}

output "database_port" {
  description = "RDS PostgreSQL port."
  value       = aws_db_instance.postgres.port
}

output "database_credentials_secret_arn" {
  description = "Secrets Manager ARN storing the PostgreSQL credentials."
  value       = aws_secretsmanager_secret.database_credentials.arn
}

output "backend_alb_dns_name" {
  description = "Public DNS name of the backend application load balancer."
  value       = aws_lb.backend.dns_name
}

output "backend_instance_id" {
  description = "Private backend EC2 instance ID."
  value       = aws_instance.backend.id
}

output "backend_ecr_repository_url" {
  description = "ECR repository URL for backend image pushes."
  value       = aws_ecr_repository.backend.repository_url
}

output "frontend_bucket_name" {
  description = "S3 bucket that stores the built frontend assets."
  value       = aws_s3_bucket.frontend.bucket
}

output "frontend_cloudfront_distribution_id" {
  description = "CloudFront distribution ID serving the frontend."
  value       = aws_cloudfront_distribution.frontend.id
}

output "frontend_cloudfront_domain_name" {
  description = "Public CloudFront domain name for the frontend."
  value       = aws_cloudfront_distribution.frontend.domain_name
}

output "llm_api_key_secret_arn" {
  description = "Secrets Manager ARN storing the LLM API key."
  value       = aws_secretsmanager_secret.llm_api_key.arn
}

output "coin_gecko_api_key_secret_arn" {
  description = "Secrets Manager ARN storing the CoinGecko API key."
  value       = aws_secretsmanager_secret.coin_gecko_api_key.arn
}
