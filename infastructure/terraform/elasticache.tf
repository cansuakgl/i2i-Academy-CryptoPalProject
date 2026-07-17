resource "random_password" "redis_auth_token" {
  length  = 32
  special = false
}

resource "aws_ssm_parameter" "redis_auth_token" {
  name        = "/${var.environment}/nomisma/redis/auth-token"
  description = "Redis auth token for the Nomisma ElastiCache replication group."
  type        = "SecureString"
  value       = random_password.redis_auth_token.result

  tags = {
    Name = "${local.name_prefix}-redis-auth-token"
  }
}

resource "aws_elasticache_subnet_group" "redis" {
  name       = "${local.name_prefix}-redis-subnets"
  subnet_ids = [for subnet in aws_subnet.private : subnet.id]

  tags = {
    Name = "${local.name_prefix}-redis-subnets"
  }
}

resource "aws_elasticache_parameter_group" "redis" {
  name   = "${local.name_prefix}-redis-params"
  family = "redis7"

  parameter {
    name  = "maxmemory-policy"
    value = "volatile-lru"
  }
}

resource "aws_elasticache_replication_group" "redis" {
  replication_group_id       = replace("${local.name_prefix}-redis", "-", "")
  description                = "Latest-asset Redis cache for Nomisma."
  engine                     = "redis"
  engine_version             = var.redis_engine_version
  node_type                  = var.redis_node_type
  port                       = var.redis_port
  parameter_group_name       = aws_elasticache_parameter_group.redis.name
  subnet_group_name          = aws_elasticache_subnet_group.redis.name
  security_group_ids         = [aws_security_group.redis.id]
  num_cache_clusters         = 1
  automatic_failover_enabled = false
  at_rest_encryption_enabled = true
  transit_encryption_enabled = true
  auth_token                 = random_password.redis_auth_token.result
  apply_immediately          = true

  tags = {
    Name = "${local.name_prefix}-redis"
  }
}
