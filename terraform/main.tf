
terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  region = "ap-northeast-2"
}

data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"]

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }
}

resource "aws_instance" "dream" {
  ami           = data.aws_ami.ubuntu.id
  instance_type = "t3.medium"

  associate_public_ip_address = true

  # AWS에 이미 등록된 키 페어 이름
  key_name = "YOUR_KEY_PAIR_NAME"

  root_block_device {
    volume_size = 30
    volume_type = "gp3"
    encrypted   = true
  }

  user_data = <<-EOF
    #!/bin/bash
    apt-get update
    apt-get install -y docker.io docker-compose-v2
    systemctl enable --now docker
    usermod -aG docker ubuntu
  EOF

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

