package com.kodsantai.neobrutalism.iconpack.core

/** A launchable activity, always with its full class name. */
data class Component(val packageName: String, val className: String) {
    override fun toString() = "ComponentInfo{$packageName/$className}"

    companion object {
        /** Expands the `.Class` shorthand. */
        fun of(packageName: String, className: String) =
            Component(packageName, if (className.startsWith('.')) packageName + className else className)
    }
}

/** Which icon themes which activity. Exact matches only, because that is what launchers do. */
class ComponentIndex(private val iconByComponent: Map<Component, Int>) {
    operator fun get(component: Component): Int? = iconByComponent[component]

    companion object {
        fun parse(lines: Sequence<String>): ComponentIndex {
            val map = HashMap<Component, Int>()
            for (line in lines) {
                val f = line.split('\t')
                val index = f.getOrNull(2)?.toIntOrNull() ?: continue
                if (f[0].isNotBlank() && f[1].isNotBlank()) map[Component.of(f[0], f[1])] = index
            }
            return ComponentIndex(map)
        }
    }
}

/** How much of the device this pack covers. */
data class Coverage(val themed: Int, val total: Int) {
    /** Rounded down, so 100% really means every app. */
    val percent get() = if (total == 0) 0 else themed * 100 / total
    val missing get() = total - themed
}
