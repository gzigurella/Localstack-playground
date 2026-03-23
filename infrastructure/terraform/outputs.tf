output "sqs_queue_urls" {
  value = module.sqs.queue_urls
}

output "s3_bucket_names" {
  value = module.s3.bucket_names
}

output "dynamodb_table_names" {
  value = module.dynamodb.table_names
}

output "sns_topic_arns" {
  value = module.sns.topic_arns
}
