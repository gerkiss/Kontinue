package me.gkiss01

import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.*
import me.gkiss01.pagination.demo.module
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest {

    @Test
    fun testRoot() = testApplication {
        application {
            module()
        }
        client.get("/").apply {
            assertEquals(HttpStatusCode.OK, status)
        }
    }

}
