# --------------------------------------------------
# Employee Notifications Topic
# For employee event notifications
# --------------------------------------------------

resource "aws_sns_topic" "employee_notifications" {
  name = var.fifo_topics ? "${var.employee_notifications_topic_name}.fifo" : var.employee_notifications_topic_name

  fifo_topic                        = var.fifo_topics
  content_based_deduplication       = var.fifo_topics ? var.content_based_deduplication : false

  tags = merge(var.tags, {
    Name    = var.employee_notifications_topic_name
    Purpose = "employee-event-notifications"
    Service = "employee"
  })
}

# --------------------------------------------------
# Analytics Updates Topic
# For analytics update notifications
# --------------------------------------------------

resource "aws_sns_topic" "analytics_updates" {
  name = var.fifo_topics ? "${var.analytics_updates_topic_name}.fifo" : var.analytics_updates_topic_name

  fifo_topic                        = var.fifo_topics
  content_based_deduplication       = var.fifo_topics ? var.content_based_deduplication : false

  tags = merge(var.tags, {
    Name    = var.analytics_updates_topic_name
    Purpose = "analytics-updates"
    Service = "analytics"
  })
}
