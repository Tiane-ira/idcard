package com.example.demoapp.idphoto.api

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

object RemoveBgClient {

    private const val API_URL = "https://api.remove.bg/v1.0/removebg"

    suspend fun removeBackground(bitmap: Bitmap, apiKey: String): Bitmap = withContext(Dispatchers.IO) {
        val imageBytes = ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }

        val boundary = "----Boundary${System.currentTimeMillis()}"
        val url = URL(API_URL)
        val conn = url.openConnection() as HttpURLConnection

        try {
            conn.requestMethod = "POST"
            conn.setRequestProperty("X-Api-Key", apiKey)
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            conn.doOutput = true
            conn.connectTimeout = 30000
            conn.readTimeout = 30000

            val outputStream = DataOutputStream(conn.outputStream)
            outputStream.writeBytes("--$boundary\r\n")
            outputStream.writeBytes("Content-Disposition: form-data; name=\"image_file\"; filename=\"photo.png\"\r\n")
            outputStream.writeBytes("Content-Type: image/png\r\n\r\n")
            outputStream.write(imageBytes)
            outputStream.writeBytes("\r\n")
            outputStream.writeBytes("--$boundary--\r\n")
            outputStream.flush()
            outputStream.close()

            val responseCode = conn.responseCode
            if (responseCode == 200) {
                val responseBytes = conn.inputStream.use { it.readBytes() }
                BitmapFactory.decodeByteArray(responseBytes, 0, responseBytes.size)
                    ?: throw Exception("无法解析返回图片")
            } else {
                val error = conn.errorStream?.use { it.readBytes()?.toString(Charsets.UTF_8) } ?: "未知错误"
                throw Exception("API 错误 ($responseCode): $error")
            }
        } finally {
            conn.disconnect()
        }
    }
}
