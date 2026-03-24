rootProject.name = "hr-analytics-playground"

include(
    "employee-processing",
    "salary-analytics",
    "career-replay",
    "datasets"
)

// Include demo module
include("scripts:demo")
project(":scripts:demo").projectDir = file("scripts/demo")
