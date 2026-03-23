# --------------------------------------------------
# Employee Data Bucket Outputs
# --------------------------------------------------

output "employee_data_bucket_id" {
  description = "ID (name) of the employee-data bucket"
  value       = aws_s3_bucket.employee_data.id
}

output "employee_data_bucket_arn" {
  description = "ARN of the employee-data bucket"
  value       = aws_s3_bucket.employee_data.arn
}

output "employee_data_bucket_name" {
  description = "Name of the employee-data bucket"
  value       = aws_s3_bucket.employee_data.bucket
}

# --------------------------------------------------
# Employee Snapshots Bucket Outputs
# --------------------------------------------------

output "employee_snapshots_bucket_id" {
  description = "ID (name) of the employee-snapshots bucket"
  value       = aws_s3_bucket.employee_snapshots.id
}

output "employee_snapshots_bucket_arn" {
  description = "ARN of the employee-snapshots bucket"
  value       = aws_s3_bucket.employee_snapshots.arn
}

output "employee_snapshots_bucket_name" {
  description = "Name of the employee-snapshots bucket"
  value       = aws_s3_bucket.employee_snapshots.bucket
}

# --------------------------------------------------
# Analytics Reports Bucket Outputs
# --------------------------------------------------

output "analytics_reports_bucket_id" {
  description = "ID (name) of the analytics-reports bucket"
  value       = aws_s3_bucket.analytics_reports.id
}

output "analytics_reports_bucket_arn" {
  description = "ARN of the analytics-reports bucket"
  value       = aws_s3_bucket.analytics_reports.arn
}

output "analytics_reports_bucket_name" {
  description = "Name of the analytics-reports bucket"
  value       = aws_s3_bucket.analytics_reports.bucket
}

# --------------------------------------------------
# Aggregated Outputs
# --------------------------------------------------

output "all_bucket_arns" {
  description = "Map of all bucket names to their ARNs"
  value = {
    "employee-data"       = aws_s3_bucket.employee_data.arn
    "employee-snapshots"  = aws_s3_bucket.employee_snapshots.arn
    "analytics-reports"   = aws_s3_bucket.analytics_reports.arn
  }
}

output "all_bucket_names" {
  description = "Map of bucket keys to their actual bucket names"
  value = {
    "employee-data"       = aws_s3_bucket.employee_data.bucket
    "employee-snapshots"  = aws_s3_bucket.employee_snapshots.bucket
    "analytics-reports"   = aws_s3_bucket.analytics_reports.bucket
  }
}
