// Prints the module list as a JSON array; CI builds its per-module matrix from it.
tasks.register("listModules") {
    val modules = subprojects.map { it.path.removePrefix(":") }
    doLast { println(modules.joinToString(",", "[", "]") { "\"$it\"" }) }
}
