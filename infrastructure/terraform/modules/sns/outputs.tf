# --------------------------------------------------
# Employee Notifications Topic Outputs
# --------------------------------------------------

output "employee_notifications_topic_arn" {
  description = "ARN of the employee-notifications topic"
  value       = aws_sns_topic.employee_notifications.arn
}

output "employee_notifications_topic_name" {
  description = "Name of the employee-notifications topic"
  value       = aws_sns_topic.employee_notifications.name
}

output "employee_notifications_topic_id" {
  description = "ID of the employee-notifications topic"
  value       = aws_sns_topic.employee_notifications.id
}

# --------------------------------------------------
# Analytics Updates Topic Outputs
# --------------------------------------------------

output "analytics_updates_topic_arn" {
  description = "ARN of the analytics-updates topic"
  value       = aws_sns_topic.analytics_updates.arn
}

output "analytics_updates_topic_name" {
  description = "Name of the analytics-updates topic"
  value       = aws_sns_topic.analytics_updates.name
}

output "analytics_updates_topic_id" {
  description = "ID of the analytics-updates topic"
  value       = aws_sns_topic.analytics_updates.id
}

# --------------------------------------------------
# Aggregated Outputs
# --------------------------------------------------

output "all_topic_arns" {
  description = "Map of all topic names to their ARNs"
  value = {
    "employee-notifications" = aws_sns_topic.employee_notifications.arn
    "analytics-updates"      = aws_sns_topic.analytics_updates.arn
  }
}

output "all_topic_names" {
  description = "Map of topic keys to their actual topic names"
  value = {
    "employee-notifications" = aws_sns_topic.employee_notifications.name
    "analytics-updates"      = aws_sns_topic.analytics_updates.name
  }
}
