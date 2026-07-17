data "aws_availability_zones" "available" {
  state = "available"
}

locals {
  name_prefix = "nomisma-${var.environment}"
  azs         = slice(data.aws_availability_zones.available.names, 0, 2)
}
