package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.reportingIssues() {
    +"[Search existing issues](https://github.com/jillesvangurp/geogeometry/issues) first. Add details to a matching issue or [open a new one](https://github.com/jillesvangurp/geogeometry/issues/new)."

    section("Report a bug") {
        +"A small Kotlin example with made-up coordinates is often enough to reproduce a bug. Include the following details."
        unorderedList(
            "GeoGeometry version and platform, such as JVM, JavaScript, or iOS.",
            "The function call and the smallest input that reproduces the problem.",
            "Expected and actual results, including units. If an exception occurred, include the stack trace.",
            "Any relevant details about coordinate order, holes in a polygon, or a crossing at ±180° longitude.",
        )
        +"If you compared the result with a specification or another tool, link to it and give the tolerance you expect."
    }

    section("Request a change") {
        +"Describe what you want to do and where the current API gets in the way. A short example of the call you would like to write helps explain the change."
    }
}
