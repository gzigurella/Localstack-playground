# --------------------------------------------------
# Employee Events Queue Outputs
# --------------------------------------------------

output "employee_events_queue_id" {
  description = "ID of the employee-events queue"
  value       = aws_sqs_queue.employee_events.id
}

output "employee_events_queue_arn" {
  description = "ARN of the employee-events queue"
  value       = aws_sqs_queue.employee_events.arn
}

output "employee_events_queue_url" {
  description = "URL of the employee-events queue"
  value       = aws_sqs_queue.employee_events.url
}

output "employee_events_queue_name" {
  description = "Name of the employee-events queue"
  value       = aws_sqs_queue.employee_events.name
}

# --------------------------------------------------
# Employee Events DLQ Outputs
# --------------------------------------------------

output "employee_events_dlq_id" {
  description = "ID of the employee-events-dlq queue"
  value       = aws_sqs_queue.employee_events_dlq.id
}

output "employee_events_dlq_arn" {
  description = "ARN of the employee-events-dlq queue"
  value       = aws_sqs_queue.employee_events_dlq.arn
}

output "employee_events_dlq_url" {
  description = "URL of the employee-events-dlq queue"
  value       = aws_sqs_queue.employee_events_dlq.url
}

output "employee_events_dlq_name" {
  description = "Name of the employee-events-dlq queue"
  value       = aws_sqs_queue.employee_events_dlq.name
}

# --------------------------------------------------
# Analytics Events Queue Outputs
# --------------------------------------------------

output "analytics_events_queue_id" {
  description = "ID of the analytics-events queue"
  value       = aws_sqs_queue.analytics_events.id
}

output "analytics_events_queue_arn" {
  description = "ARN of the analytics-events queue"
  value       = aws_sqs_queue.analytics_events.arn
}

output "analytics_events_queue_url" {
  description = "URL of the analytics-events queue"
  value       = aws_sqs_queue.analytics_events.url
}

output "analytics_events_queue_name" {
  description = "Name of the analytics-events queue"
  value       = aws_sqs_queue.analytics_events.name
}

# --------------------------------------------------
# Analytics Events DLQ Outputs
# --------------------------------------------------

output "analytics_events_dlq_id" {
  description = "ID of the analytics-events-dlq queue"
  value       = aws_sqs_queue.analytics_events_dlq.id
}

output "analytics_events_dlq_arn" {
  description = "ARN of the analytics-events-dlq queue"
  value       = aws_sqs_queue.analytics_events_dlq.arn
}

output "analytics_events_dlq_url" {
  description = "URL of the analytics-events-dlq queue"
  value       = aws_sqs_queue.analytics_events_dlq.url
}

output "analytics_events_dlq_name" {
  description = "Name of the analytics-events-dlq queue"
  value       = aws_sqs_queue.analytics_events_dlq.name
}

# --------------------------------------------------
# Aggregated Outputs
# --------------------------------------------------

output "all_queue_arns" {
  description = "Map of all queue names to their ARNs"
  value = {
    "employee-events"        = aws_sqs_queue.employee_events.arn
    "employee-events-dlq"    = aws_sqs_queue.employee_events_dlq.arn
    "analytics-events"       = aws_sqs_queue.analytics_events.arn
    "analytics-events-dlq"   = aws_sqs_queue.analytics_events_dlq.arn
  }
}

output "all_queue_urls" {
  description = "Map of all queue names to their URLs"
  value = {
    "employee-events"        = aws_sqs_queue.employee_events.url
    "employee-events-dlq"    = aws_sqs_queue.employee_events_dlq.url
    "analytics-events"       = aws_sqs_queue.analytics_events.url
    "analytics-events-dlq"   = aws_sqs_queue.analytics_events_dlq.url
  }
}
