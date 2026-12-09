rootProject.name = "riverbank"

include("common", "platform", "api-gateway", "flow-tests")
include(*file("services.txt").readLines().filter { it.isNotBlank() }.toTypedArray())
