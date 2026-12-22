terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  region  = "ap-northeast-2"
  profile = "dream"
}

data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"]

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }
}

# EC2의 SSM 접근 권한
resource "aws_iam_role" "ec2_ssm" {
  name = "dream-ec2-ssm-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Principal = {
        Service = "ec2.amazonaws.com"
      }
      Action = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "ssm" {
  role       = aws_iam_role.ec2_ssm.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_instance_profile" "ssm" {
  name = "dream-ec2-profile"
  role = aws_iam_role.ec2_ssm.name
}

# EC2 생성
resource "aws_instance" "dream" {
  ami           = data.aws_ami.ubuntu.id
  instance_type = "t3.medium"

  associate_public_ip_address = true
  iam_instance_profile        = aws_iam_instance_profile.ssm.name

  root_block_device {
    volume_size = 30
    volume_type = "gp3"
    encrypted   = true
  }

  metadata_options {
    http_tokens = "required"
  }

  user_data = <<-EOF
    #!/bin/bash
    set -e

    apt-get update
    apt-get install -y docker.io docker-compose-v2

    systemctl enable --now docker
    usermod -aG docker ubuntu

    if ! snap list amazon-ssm-agent >/dev/null 2>&1; then
      snap install amazon-ssm-agent --classic
    fi

    snap start --enable amazon-ssm-agent

    mkdir -p /home/ubuntu/dream-department-store
    chown ubuntu:ubuntu /home/ubuntu/dream-department-store
  EOF

  depends_on = [
    aws_iam_role_policy_attachment.ssm
  ]

  tags = {
    Name = "dream-ec2"
  }
}

output "public_ip" {
  value = aws_instance.dream.public_ip
}

output "instance_id" {
  value = aws_instance.dream.id
}
