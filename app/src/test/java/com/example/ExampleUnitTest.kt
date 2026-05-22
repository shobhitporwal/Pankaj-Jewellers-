package com.example

import org.junit.Assert.*
import org.junit.Test
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.io.File

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testFetchRates() {
    val sb = StringBuilder()
    try {
      val client = OkHttpClient().newBuilder()
        .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .build()
      
      // 1. Handshake
      val handshakeUrl = "https://emeraldbullion.com:10002/socket.io/?EIO=4&transport=polling"
      val req1 = Request.Builder().url(handshakeUrl).build()
      val resp1 = client.newCall(req1).execute()
      val body1 = resp1.body?.string() ?: ""
      sb.append("1. HANDSHAKE: $body1\n\n")
      
      // The handshake response looks like: 0{"sid":"...","upgrades":...}
      if (!body1.startsWith("0{")) {
        sb.append("Error: Unsupported handshake format\n")
        File("diagnostic_output.txt").writeText(sb.toString())
        return
      }
      val sidRegex = "\"sid\"\\s*:\\s*\"([^\"]+)\"".toRegex()
      val match = sidRegex.find(body1)
      if (match == null) {
        sb.append("Error: SID not found\n")
        File("diagnostic_output.txt").writeText(sb.toString())
        return
      }
      val sid = match.groupValues[1]
      sb.append("PARSED SID: $sid\n\n")

      // 2. Connect to default namespace (Socket.IO protocol)
      // Standard message: 40
      val pollingUrl = "https://emeraldbullion.com:10002/socket.io/?EIO=4&transport=polling&sid=$sid"
      val mediaType = "text/plain;charset=UTF-8".toMediaType()
      
      val reqConnect = Request.Builder()
        .url(pollingUrl)
        .post("40".toRequestBody(mediaType))
        .build()
      val respConnect = client.newCall(reqConnect).execute()
      sb.append("2. CONNECT POST: Code=${respConnect.code} Body=${respConnect.body?.string()}\n\n")

      // 3. Emit "Client" and "room" events
      // Pattern: 42["Client","emeraldbullion"] and 42["room","emeraldbullion"]
      val reqEmitClient = Request.Builder()
        .url(pollingUrl)
        .post("42[\"Client\",\"emeraldbullion\"]".toRequestBody(mediaType))
        .build()
      val respEmitClient = client.newCall(reqEmitClient).execute()
      sb.append("3a. EMIT CLIENT POST: Code=${respEmitClient.code} Body=${respEmitClient.body?.string()}\n\n")

      val reqEmitRoom = Request.Builder()
        .url(pollingUrl)
        .post("42[\"room\",\"emeraldbullion\"]".toRequestBody(mediaType))
        .build()
      val respEmitRoom = client.newCall(reqEmitRoom).execute()
      sb.append("3b. EMIT ROOM POST: Code=${respEmitRoom.code} Body=${respEmitRoom.body?.string()}\n\n")

      // 4. Do poll GET requests to read data
      sb.append("=== STARTING POLL READ LOOP ===\n")
      for (iteration in 1..4) {
        val reqPoll = Request.Builder()
          .url(pollingUrl)
          .build()
        val respPoll = client.newCall(reqPoll).execute()
        val pollBody = respPoll.body?.string() ?: ""
        sb.append("POLL $iteration: Code=${respPoll.code} Body=\n$pollBody\n\n")
        // Sleep slightly to let updates arrive
        Thread.sleep(1000)
      }

      File("diagnostic_output.txt").writeText(sb.toString())
    } catch (e: Exception) {
      sb.append("ERROR IN RUN: ${e.message}\n${e.stackTraceToString()}\n")
      File("diagnostic_output.txt").writeText(sb.toString())
      e.printStackTrace()
    }
  }
}
