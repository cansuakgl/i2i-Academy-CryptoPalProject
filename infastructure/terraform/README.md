# Nomisma Terraform Bootstrap

This directory sets up the first shared AWS environment for Nomisma with:

- AWS provider/auth configuration ready for local Terraform use
- a VPC with public and private subnets
- a future app security group for EC2 instances
- an ElastiCache Redis replication group for asset caching
- an SSM SecureString parameter that stores the Redis auth token

## Authentication

Terraform can use either:

- a named AWS CLI profile through `aws_profile`
- standard AWS environment variables such as `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, and `AWS_SESSION_TOKEN`

Example using an AWS CLI profile:

```powershell
aws configure --profile nomisma
```

## Getting Started

```powershell
cd infastructure/terraform
copy terraform.tfvars.example terraform.tfvars
terraform init
terraform plan
```

## Outputs You Will Use Later

- `redis_primary_endpoint`
- `redis_port`
- `redis_auth_token_ssm_parameter`
- `app_security_group_id`

For the Spring app on AWS, plan to set:

```text
SPRING_DATA_REDIS_HOST=<redis_primary_endpoint>
SPRING_DATA_REDIS_PORT=<redis_port>
SPRING_DATA_REDIS_PASSWORD=<value loaded from SSM>
SPRING_DATA_REDIS_SSL_ENABLED=true
```

## Notes

- Redis is placed in private subnets and is intended to be reached from future EC2 instances using the exported app security group.
- No EC2 instances are created yet.
- This stack is single-environment and intentionally avoids NAT Gateway costs at this stage.
