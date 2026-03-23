# --------------------------------------------------
# Dead Letter Queues
# --------------------------------------------------

resource "aws_sqs_queue" "employee_events_dlq" {
  name                      = "employee-events-dlq"
  message_retention_seconds = var.dlq_message_retention_seconds

  tags = merge(var.tags, {
    Name      = "employee-events-dlq"
    QueueType = "dead-letter"
    Service   = "employee"
  })
}

resource "aws_sqs_queue" "analytics_events_dlq" {
  name                      = "analytics-events-dlq"
  message_retention_seconds = var.dlq_message_retention_seconds

  tags = merge(var.tags, {
    Name      = "analytics-events-dlq"
    QueueType = "dead-letter"
    Service   = "analytics"
  })
}

# --------------------------------------------------
# Main Queues
# --------------------------------------------------

resource "aws_sqs_queue" "employee_events" {
  name                        = "employee-events"
  visibility_timeout_seconds  = var.employee_events_visibility_timeout_seconds
  message_retention_seconds   = var.employee_events_message_retention_seconds
  receive_wait_time_seconds   = 10 # Long polling
  delay_seconds               = 0

  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.employee_events_dlq.arn
    maxReceiveCount     = var.employee_events_max_receive_count
  })

  tags = merge(var.tags, {
    Name      = "employee-events"
    QueueType = "main"
    Service   = "employee"
  })
}

resource "aws_sqs_queue" "analytics_events" {
  name                        = "analytics-events"
  visibility_timeout_seconds  = var.analytics_events_visibility_timeout_seconds
  message_retention_seconds   = var.analytics_events_message_retention_seconds
  receive_wait_time_seconds   = 10 # Long polling
  delay_seconds               = 0

  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.analytics_events_dlq.arn
    maxReceiveCount     = var.analytics_events_max_receive_count
  })

  tags = merge(var.tags, {
    Name      = "analytics-events"
    QueueType = "main"
    Service   = "analytics"
  })
}
