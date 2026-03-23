variable "tags" {
  description = "Common tags to apply to all SQS resources"
  type        = map(string)
  default     = {}
}

variable "employee_events_max_receive_count" {
  description = "Maximum receive count before message goes to DLQ for employee-events queue"
  type        = number
  default     = 5
}

variable "analytics_events_max_receive_count" {
  description = "Maximum receive count before message goes to DLQ for analytics-events queue"
  type        = number
  default     = 3
}

variable "employee_events_visibility_timeout_seconds" {
  description = "Visibility timeout for employee-events queue"
  type        = number
  default     = 30
}

variable "analytics_events_visibility_timeout_seconds" {
  description = "Visibility timeout for analytics-events queue"
  type        = number
  default     = 30
}

variable "employee_events_message_retention_seconds" {
  description = "Message retention period for employee-events queue"
  type        = number
  default     = 1209600 # 14 days
}

variable "analytics_events_message_retention_seconds" {
  description = "Message retention period for analytics-events queue"
  type        = number
  default     = 1209600 # 14 days
}

variable "dlq_message_retention_seconds" {
  description = "Message retention period for dead letter queues"
  type        = number
  default     = 1209600 # 14 days
}
