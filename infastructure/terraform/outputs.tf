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

output "redis_security_group_id" {
  description = "Security group protecting the Redis cluster."
  value       = aws_security_group.redis.id
}

output "redis_primary_endpoint" {
  description = "Primary Redis endpoint for application configuration."
  value       = aws_elasticache_replication_group.redis.primary_endpoint_address
}

output "redis_port" {
  description = "Port exposed by the Redis replication group."
  value       = aws_elasticache_replication_group.redis.port
}

output "redis_auth_token_ssm_parameter" {
  description = "SSM parameter name that stores the Redis auth token."
  value       = aws_ssm_parameter.redis_auth_token.name
}
