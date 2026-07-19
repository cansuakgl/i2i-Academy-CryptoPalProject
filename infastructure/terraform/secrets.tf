resource "random_password" "redis_auth_token" {
  length  = 32
  special = false
}

resource "random_password" "postgres_password" {
  length  = 32
  special = false
}

resource "aws_secretsmanager_secret" "redis_auth_token" {
  name = "${local.name_prefix}/redis/auth-token"

  tags = {
    Name = "${local.name_prefix}-redis-auth-token"
  }
}

resource "aws_secretsmanager_secret_version" "redis_auth_token" {
  secret_id     = aws_secretsmanager_secret.redis_auth_token.id
  secret_string = random_password.redis_auth_token.result
}

resource "aws_secretsmanager_secret" "database_credentials" {
  name = "${local.name_prefix}/database/credentials"

  tags = {
    Name = "${local.name_prefix}-database-credentials"
  }
}

resource "aws_secretsmanager_secret_version" "database_credentials" {
  secret_id = aws_secretsmanager_secret.database_credentials.id
  secret_string = jsonencode({
    username = var.postgres_username
    password = random_password.postgres_password.result
    db_name  = var.postgres_db_name
  })
}

resource "aws_secretsmanager_secret" "llm_api_key" {
  name = "${local.name_prefix}/backend/llm-api-key"

  tags = {
    Name = "${local.name_prefix}-llm-api-key"
  }
}

resource "aws_secretsmanager_secret_version" "llm_api_key" {
  secret_id     = aws_secretsmanager_secret.llm_api_key.id
  secret_string = var.llm_api_key
}

resource "aws_secretsmanager_secret" "coin_gecko_api_key" {
  name = "${local.name_prefix}/backend/coin-gecko-api-key"

  tags = {
    Name = "${local.name_prefix}-coin-gecko-api-key"
  }
}

resource "aws_secretsmanager_secret_version" "coin_gecko_api_key" {
  secret_id     = aws_secretsmanager_secret.coin_gecko_api_key.id
  secret_string = var.coin_gecko_api_key
}
