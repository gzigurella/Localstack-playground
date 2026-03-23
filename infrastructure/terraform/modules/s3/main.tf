# --------------------------------------------------
# Employee Data Bucket (CSV Imports)
# --------------------------------------------------

resource "aws_s3_bucket" "employee_data" {
  bucket = var.employee_data_bucket_name

  tags = merge(var.tags, {
    Name      = var.employee_data_bucket_name
    Purpose   = "csv-imports"
    Service   = "employee"
  })
}

resource "aws_s3_bucket_versioning" "employee_data" {
  bucket = aws_s3_bucket.employee_data.id
  versioning_configuration {
    status = var.enable_versioning ? "Enabled" : "Suspended"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "employee_data" {
  bucket = aws_s3_bucket.employee_data.id

  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

# --------------------------------------------------
# Employee Snapshots Bucket (Event Snapshots Backup)
# --------------------------------------------------

resource "aws_s3_bucket" "employee_snapshots" {
  bucket = var.employee_snapshots_bucket_name

  tags = merge(var.tags, {
    Name      = var.employee_snapshots_bucket_name
    Purpose   = "event-snapshots-backup"
    Service   = "employee"
  })
}

resource "aws_s3_bucket_versioning" "employee_snapshots" {
  bucket = aws_s3_bucket.employee_snapshots.id
  versioning_configuration {
    status = var.enable_versioning ? "Enabled" : "Suspended"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "employee_snapshots" {
  bucket = aws_s3_bucket.employee_snapshots.id

  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

# --------------------------------------------------
# Analytics Reports Bucket (Generated Reports)
# --------------------------------------------------

resource "aws_s3_bucket" "analytics_reports" {
  bucket = var.analytics_reports_bucket_name

  tags = merge(var.tags, {
    Name      = var.analytics_reports_bucket_name
    Purpose   = "generated-reports"
    Service   = "analytics"
  })
}

resource "aws_s3_bucket_versioning" "analytics_reports" {
  bucket = aws_s3_bucket.analytics_reports.id
  versioning_configuration {
    status = var.enable_versioning ? "Enabled" : "Suspended"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "analytics_reports" {
  bucket = aws_s3_bucket.analytics_reports.id

  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}
