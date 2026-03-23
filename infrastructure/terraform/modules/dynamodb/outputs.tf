# --------------------------------------------------
# Employee Snapshots Table Outputs
# --------------------------------------------------

output "employee_snapshots_table_name" {
  description = "Name of the employee-snapshots table"
  value       = aws_dynamodb_table.employee_snapshots.name
}

output "employee_snapshots_table_arn" {
  description = "ARN of the employee-snapshots table"
  value       = aws_dynamodb_table.employee_snapshots.arn
}

output "employee_snapshots_table_id" {
  description = "ID of the employee-snapshots table"
  value       = aws_dynamodb_table.employee_snapshots.id
}

output "employee_snapshots_table_stream_arn" {
  description = "Stream ARN of the employee-snapshots table (if enabled)"
  value       = aws_dynamodb_table.employee_snapshots.stream_arn
}

output "employee_snapshots_aggregate_type_index_name" {
  description = "Name of the aggregate-type GSI on employee-snapshots table"
  value       = "aggregate-type-index"
}

# --------------------------------------------------
# Projection Checkpoints Table Outputs
# --------------------------------------------------

output "projection_checkpoints_table_name" {
  description = "Name of the projection-checkpoints table"
  value       = aws_dynamodb_table.projection_checkpoints.name
}

output "projection_checkpoints_table_arn" {
  description = "ARN of the projection-checkpoints table"
  value       = aws_dynamodb_table.projection_checkpoints.arn
}

output "projection_checkpoints_table_id" {
  description = "ID of the projection-checkpoints table"
  value       = aws_dynamodb_table.projection_checkpoints.id
}

output "projection_checkpoints_table_stream_arn" {
  description = "Stream ARN of the projection-checkpoints table (if enabled)"
  value       = aws_dynamodb_table.projection_checkpoints.stream_arn
}

output "projection_checkpoints_last_processed_index_name" {
  description = "Name of the last-processed GSI on projection-checkpoints table"
  value       = "last-processed-index"
}

# --------------------------------------------------
# Aggregated Outputs
# --------------------------------------------------

output "all_table_arns" {
  description = "Map of all table names to their ARNs"
  value = {
    "employee-snapshots"     = aws_dynamodb_table.employee_snapshots.arn
    "projection-checkpoints" = aws_dynamodb_table.projection_checkpoints.arn
  }
}

output "all_table_names" {
  description = "Map of table keys to their actual table names"
  value = {
    "employee-snapshots"     = aws_dynamodb_table.employee_snapshots.name
    "projection-checkpoints" = aws_dynamodb_table.projection_checkpoints.name
  }
}
