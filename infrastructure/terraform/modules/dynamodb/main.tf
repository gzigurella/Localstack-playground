# --------------------------------------------------
# Employee Snapshots Table
# Stores event sourcing snapshots for employee aggregates
# --------------------------------------------------

resource "aws_dynamodb_table" "employee_snapshots" {
  name         = var.employee_snapshots_table_name
  billing_mode = var.billing_mode

  # Only set capacity if billing_mode is PROVISIONED
  read_capacity  = var.billing_mode == "PROVISIONED" ? var.employee_snapshots_read_capacity : null
  write_capacity = var.billing_mode == "PROVISIONED" ? var.employee_snapshots_write_capacity : null

  # Partition key: aggregate_id (employee UUID)
  # Sort key: version (snapshot version number)
  hash_key  = "aggregate_id"
  range_key = "version"

  attribute {
    name = "aggregate_id"
    type = "S"
  }

  attribute {
    name = "version"
    type = "N"
  }

  # GSI for querying by aggregate type
  attribute {
    name = "aggregate_type"
    type = "S"
  }

  global_secondary_index {
    name            = "aggregate-type-index"
    hash_key        = "aggregate_type"
    range_key       = "version"
    projection_type = "ALL"

    # Only set capacity if billing_mode is PROVISIONED
    read_capacity  = var.billing_mode == "PROVISIONED" ? var.employee_snapshots_read_capacity : null
    write_capacity = var.billing_mode == "PROVISIONED" ? var.employee_snapshots_write_capacity : null
  }

  # Point-in-time recovery
  point_in_time_recovery {
    enabled = var.point_in_time_recovery
  }

  # TTL for snapshot expiration (optional, stored as snapshot_ttl attribute)
  ttl {
    attribute_name = "ttl"
    enabled        = false
  }

  tags = merge(var.tags, {
    Name    = var.employee_snapshots_table_name
    Purpose = "snapshot-storage"
    Service = "employee"
  })
}

# --------------------------------------------------
# Projection Checkpoints Table
# Tracks the position/state of each projection
# --------------------------------------------------

resource "aws_dynamodb_table" "projection_checkpoints" {
  name         = var.projection_checkpoints_table_name
  billing_mode = var.billing_mode

  # Only set capacity if billing_mode is PROVISIONED
  read_capacity  = var.billing_mode == "PROVISIONED" ? var.projection_checkpoints_read_capacity : null
  write_capacity = var.billing_mode == "PROVISIONED" ? var.projection_checkpoints_write_capacity : null

  # Partition key: projection_name
  # Sort key: partition (for partitioned projections, default "0")
  hash_key  = "projection_name"
  range_key = "partition"

  attribute {
    name = "projection_name"
    type = "S"
  }

  attribute {
    name = "partition"
    type = "S"
  }

  # GSI for querying by last processed timestamp
  attribute {
    name = "last_processed_at"
    type = "N"
  }

  global_secondary_index {
    name            = "last-processed-index"
    hash_key        = "projection_name"
    range_key       = "last_processed_at"
    projection_type = "ALL"

    # Only set capacity if billing_mode is PROVISIONED
    read_capacity  = var.billing_mode == "PROVISIONED" ? var.projection_checkpoints_read_capacity : null
    write_capacity = var.billing_mode == "PROVISIONED" ? var.projection_checkpoints_write_capacity : null
  }

  # Point-in-time recovery
  point_in_time_recovery {
    enabled = var.point_in_time_recovery
  }

  tags = merge(var.tags, {
    Name    = var.projection_checkpoints_table_name
    Purpose = "projection-state-tracking"
    Service = "projections"
  })
}
