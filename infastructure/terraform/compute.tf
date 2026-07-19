data "aws_ami" "amazon_linux_2023" {
  most_recent = true
  owners      = ["137112412989"]

  filter {
    name   = "name"
    values = ["al2023-ami-2023*-x86_64"]
  }

  filter {
    name   = "state"
    values = ["available"]
  }
}

resource "aws_ecr_repository" "backend" {
  name                 = "${local.name_prefix}-backend"
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }

  tags = {
    Name = "${local.name_prefix}-backend"
  }
}

resource "aws_iam_role" "backend_ec2" {
  name = "${local.name_prefix}-backend-ec2-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Action = "sts:AssumeRole"
        Effect = "Allow"
        Principal = {
          Service = "ec2.amazonaws.com"
        }
      }
    ]
  })
}

resource "aws_iam_role_policy_attachment" "backend_ssm" {
  role       = aws_iam_role.backend_ec2.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_role_policy_attachment" "backend_ecr_read_only" {
  role       = aws_iam_role.backend_ec2.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonEC2ContainerRegistryReadOnly"
}

resource "aws_iam_role_policy" "backend_secrets" {
  name = "${local.name_prefix}-backend-secrets-policy"
  role = aws_iam_role.backend_ec2.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Action = [
          "secretsmanager:GetSecretValue",
          "secretsmanager:DescribeSecret"
        ]
        Resource = [
          aws_secretsmanager_secret.redis_auth_token.arn,
          aws_secretsmanager_secret.database_credentials.arn,
          aws_secretsmanager_secret.llm_api_key.arn,
          aws_secretsmanager_secret.coin_gecko_api_key.arn
        ]
      }
    ]
  })
}

resource "aws_iam_instance_profile" "backend" {
  name = "${local.name_prefix}-backend-profile"
  role = aws_iam_role.backend_ec2.name
}

resource "aws_lb" "backend" {
  name               = "${local.name_prefix}-backend-alb"
  load_balancer_type = "application"
  internal           = false
  security_groups    = [aws_security_group.alb.id]
  subnets            = [for subnet in aws_subnet.public : subnet.id]

  tags = {
    Name = "${local.name_prefix}-backend-alb"
  }
}

resource "aws_lb_target_group" "backend" {
  name        = "${local.name_prefix}-backend-tg"
  port        = var.backend_app_port
  protocol    = "HTTP"
  target_type = "instance"
  vpc_id      = aws_vpc.main.id

  health_check {
    enabled             = true
    healthy_threshold   = 2
    unhealthy_threshold = 3
    interval            = 30
    timeout             = 5
    path                = var.backend_health_check_path
    matcher             = "200-399"
  }

  tags = {
    Name = "${local.name_prefix}-backend-tg"
  }
}

resource "aws_lb_listener" "backend_http" {
  load_balancer_arn = aws_lb.backend.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type = "fixed-response"

    fixed_response {
      content_type = "application/json"
      message_body = "{\"code\":\"FORBIDDEN\",\"message\":\"Requests must come through the configured frontend.\"}"
      status_code  = "403"
    }
  }
}

resource "aws_lb_listener_rule" "backend_from_cloudfront" {
  listener_arn = aws_lb_listener.backend_http.arn
  priority     = 100

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.backend.arn
  }

  condition {
    http_header {
      http_header_name = "X-Origin-Verify"
      values           = [random_password.cloudfront_origin_verify.result]
    }
  }
}

resource "aws_instance" "backend" {
  ami                         = data.aws_ami.amazon_linux_2023.id
  instance_type               = var.backend_instance_type
  subnet_id                   = values(aws_subnet.private)[0].id
  vpc_security_group_ids      = [aws_security_group.app.id]
  iam_instance_profile        = aws_iam_instance_profile.backend.name
  user_data_replace_on_change = true

  user_data = templatefile("${path.module}/templates/backend-user-data.sh.tftpl", {
    aws_region                   = var.aws_region
    ecr_repository_url           = aws_ecr_repository.backend.repository_url
    ecr_registry                 = split("/", aws_ecr_repository.backend.repository_url)[0]
    backend_image_tag            = var.backend_image_tag
    backend_container_name       = "nomisma-backend"
    backend_app_port             = var.backend_app_port
    backend_host_port            = var.backend_host_port
    redis_host                   = aws_elasticache_replication_group.redis.primary_endpoint_address
    redis_port                   = aws_elasticache_replication_group.redis.port
    redis_auth_secret_id         = aws_secretsmanager_secret.redis_auth_token.id
    db_host                      = aws_db_instance.postgres.address
    db_port                      = aws_db_instance.postgres.port
    db_credentials_secret_id     = aws_secretsmanager_secret.database_credentials.id
    llm_api_key_secret_id        = aws_secretsmanager_secret.llm_api_key.id
    coin_gecko_api_key_secret_id = aws_secretsmanager_secret.coin_gecko_api_key.id
    llm_model                    = var.llm_model
    llm_history_limit            = var.llm_history_limit
  })

  depends_on = [
    aws_secretsmanager_secret_version.redis_auth_token,
    aws_secretsmanager_secret_version.database_credentials,
    aws_secretsmanager_secret_version.llm_api_key,
    aws_secretsmanager_secret_version.coin_gecko_api_key
  ]

  tags = {
    Name = "${local.name_prefix}-backend"
  }
}

resource "aws_lb_target_group_attachment" "backend" {
  target_group_arn = aws_lb_target_group.backend.arn
  target_id        = aws_instance.backend.id
  port             = var.backend_app_port
}
