package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.reportingIssues() {
    +"""
        If a calculation gives an unexpected result or an API falls short of what you need, tell us how
        you were using it. We actively use GeoGeometry in our own product at FORMATION, including for
        geofences and aligning indoor maps. Bugs and unhandled edge cases can still show up in real data.
        We aim to respond to bug reports and change requests.
    """
    +"Check whether someone has already reported the same problem or requested the same change. Add missing details to an existing issue or open a new one. [GeoGeometry issues on GitHub](https://github.com/jillesvangurp/geogeometry/issues)"

    section("Report a bug") {
        +"Include enough detail for a maintainer to reproduce the result."
        unorderedList(
            "The GeoGeometry version and the platform where it happens, such as JVM, JavaScript, or iOS.",
            "The function you called and the smallest Kotlin snippet or input geometry that reproduces the problem.",
            "The result you expected and the result you got. Include any exception and its stack trace.",
            "Relevant details about the input, such as coordinate order, units, a hole in a polygon, or a crossing at ±180° longitude.",
        )
        +"A small synthetic geometry is often enough. If you have a reference result from a specification or another tool, include it and state the tolerance you expect."
    }

    section("Request a change") {
        +"Describe what you are trying to do, where the current API gets in the way, and what outcome would help. If you have an API in mind, include a short example of how you would call it."
    }
}
