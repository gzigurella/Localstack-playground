variable "tags" {
  description = "Common tags to apply to all S3 buckets"
  type        = map(string)
  default     = {}
}

variable "employee_data_bucket_name" {
  description = "Name for the employee-data bucket (CSV imports)"
  type        = string
  default     = "employee-data"
}

variable "employee_snapshots_bucket_name" {
  description = "Name for the employee-snapshots bucket (event snapshots backup)"
  type        = string
  default     = "employee-snapshots"
}

variable "analytics_reports_bucket_name" {
  description = "Name for the analytics-reports bucket (generated reports)"
  type        = string
  default     = "analytics-reports"
}

variable "enable_versioning" {
  description = "Enable versioning for all buckets"
  type        = bool
  default     = true
}

variable "prevent_destroy" {
  description = "Prevent accidental bucket deletion"
  type        = bool
  default     = false
}
