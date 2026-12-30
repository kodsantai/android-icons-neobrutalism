package com.kodsantai.neobrutalism.iconpack.core

const val MAX_REQUEST_APPS = 30

data class RequestedApp(val label: String, val component: Component)

/** Suggests a valid drawable name for an app that has no icon yet. */
fun suggestDrawableName(app: RequestedApp): String {
    fun clean(text: String) = searchKey(text).replace(Regex("[^a-z0-9]+"), "_").trim('_')
    val name = clean(app.label).ifEmpty { clean(app.component.packageName.substringAfterLast('.')) }.ifEmpty { "icon" }
    return if (name[0].isDigit()) "_$name" else name
}

/** Pairs each app with a drawable name that is unique within the request. */
fun nameRequests(apps: List<RequestedApp>): List<Pair<RequestedApp, String>> {
    val used = HashSet<String>()
    return apps.map { app ->
        val base = suggestDrawableName(app)
        var name = base
        var n = 2
        while (!used.add(name)) name = "${base}_${n++}"
        app to name
    }
}

/** The appfilter.xml that goes into a request email, ready to paste into the generator's data. */
fun requestAppFilter(named: List<Pair<RequestedApp, String>>): String = buildString {
    append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n")
    for ((app, drawable) in named) {
        append("    <item component=\"").append(xmlEscape(app.component.toString()))
        append("\" drawable=\"").append(xmlEscape(drawable))
        append("\" name=\"").append(xmlEscape(app.label)).append("\"/>\n")
    }
    append("</resources>\n")
}

/** Escapes text for an XML attribute and drops characters XML 1.0 does not allow. */
fun xmlEscape(text: String): String = buildString(text.length) {
    for (c in text) when {
        c == '&' -> append("&amp;")
        c == '<' -> append("&lt;")
        c == '>' -> append("&gt;")
        c == '"' -> append("&quot;")
        c == '\'' -> append("&apos;")
        c == '\n' || c == '\t' || c == '\r' -> append(' ')
        c < ' ' || c == '\uFFFE' || c == '\uFFFF' -> Unit
        else -> append(c)
    }
}
