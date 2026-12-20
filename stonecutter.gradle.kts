plugins {
    id("dev.kikugie.stonecutter")
}
stonecutter active "26.2" /* [SC] DO NOT EDIT */

// `//? if fabric` / `//? if neoforge`: the loader comes from the project name (<mc> or <mc>-neoforge)
stonecutter parameters {
    constants.match(if (current.project.endsWith("-neoforge")) "neoforge" else "fabric", "fabric", "neoforge")
}
