variable "tags" {
  description = "Common tags to apply to all SNS topics"
  type        = map(string)
  default     = {}
}

variable "employee_notifications_topic_name" {
  description = "Name for the employee-notifications topic"
  type        = string
  default     = "employee-notifications"
}

variable "analytics_updates_topic_name" {
  description = "Name for the analytics-updates topic"
  type        = string
  default     = "analytics-updates"
}

variable "fifo_topics" {
  description = "Whether to create FIFO topics (append .fifo to names automatically)"
  type        = bool
  default     = false
}

variable "content_based_deduplication" {
  description = "Enable content-based deduplication for FIFO topics"
  type        = bool
  default     = false
}
