module "sqs" {
  source = "./modules/sqs"
  
  environment = var("environment")
  project_name = var("project_name")
  tags         = var("tags")
}

module "s3" {
  source = "./modules/s3"
  
  environment = var("environment")
  project_name = var("project_name")
  tags         = var("tags")
}

module "dynamodb" {
  source = "./modules/dynamodb"
  
  environment = var("environment")
  project_name = var("project_name")
  tags         = var("tags")
}

module "sns" {
  source = "./modules/sns"
  
  environment = var("environment")
  project_name = var("project_name")
  tags         = var("tags")
}
