package com.kodsantai.neobrutalism.iconpack.core

import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test

class IconRequestTest {
    private fun app(label: String, pkg: String = "com.example.app") = RequestedApp(label, Component(pkg, "$pkg.Main"))

    @Test fun `suggests valid drawable names`() {
        assertEquals("cafe_go", suggestDrawableName(app("Café & Go!")))
        assertEquals("_9gag", suggestDrawableName(app("9GAG")))
        assertEquals("wechat", suggestDrawableName(app("微信", "com.tencent.wechat")))
        assertEquals("icon", suggestDrawableName(app("微信", "微")))
    }

    @Test fun `names are unique within a request`() {
        assertEquals(listOf("mail", "mail_2", "mail_3"), nameRequests(List(3) { app("Mail") }).map { it.second })
    }

    @Test fun `xml survives hostile labels`() {
        val label = "A&B <\"it's\"> \u0001]]>"
        val xml = requestAppFilter(nameRequests(listOf(app(label), app("Plain"))))
        val items = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.byteInputStream())
            .getElementsByTagName("item")

        assertEquals(2, items.length)
        val first = items.item(0).attributes
        assertEquals("ComponentInfo{com.example.app/com.example.app.Main}", first.getNamedItem("component").nodeValue)
        assertEquals("a_b_it_s", first.getNamedItem("drawable").nodeValue)
        assertEquals(label.replace("\u0001", ""), first.getNamedItem("name").nodeValue)
    }
}
