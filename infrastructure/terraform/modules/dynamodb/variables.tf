variable "tags" {
  description = "Common tags to apply to all DynamoDB tables"
  type        = map(string)
  default     = {}
}

variable "employee_snapshots_table_name" {
  description = "Name for the employee-snapshots table"
  type        = string
  default     = "employee-snapshots"
}

variable "projection_checkpoints_table_name" {
  description = "Name for the projection-checkpoints table"
  type        = string
  default     = "projection-checkpoints"
}

variable "billing_mode" {
  description = "Billing mode for DynamoDB tables (PAY_PER_REQUEST or PROVISIONED)"
  type        = string
  default     = "PAY_PER_REQUEST"
}

variable "employee_snapshots_read_capacity" {
  description = "Read capacity units for employee-snapshots table (only used if billing_mode is PROVISIONED)"
  type        = number
  default     = 5
}

variable "employee_snapshots_write_capacity" {
  description = "Write capacity units for employee-snapshots table (only used if billing_mode is PROVISIONED)"
  type        = number
  default     = 5
}

variable "projection_checkpoints_read_capacity" {
  description = "Read capacity units for projection-checkpoints table (only used if billing_mode is PROVISIONED)"
  type        = number
  default     = 1
}

variable "projection_checkpoints_write_capacity" {
  description = "Write capacity units for projection-checkpoints table (only used if billing_mode is PROVISIONED)"
  type        = number
  default     = 1
}

variable "point_in_time_recovery" {
  description = "Enable point-in-time recovery for DynamoDB tables"
  type        = bool
  default     = true
}
