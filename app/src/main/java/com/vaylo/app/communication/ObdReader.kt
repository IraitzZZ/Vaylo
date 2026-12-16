package com.vaylo.app.communication

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.util.UUID
import kotlin.concurrent.thread
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.resume

internal object ObdReader {
    private val serialPort = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")

    // Caller requests BLUETOOTH_CONNECT. Revoked or missing permissions surface as a read failure.
    @SuppressLint("MissingPermission")
    suspend fun read(device: BluetoothDevice): List<String> = withTimeout(18_000) {
        suspendCancellableCoroutine { continuation ->
            val socket = device.createRfcommSocketToServiceRecord(serialPort)
            continuation.invokeOnCancellation { runCatching { socket.close() } }
            thread(name = "Vaylo-OBD", isDaemon = true) {
                try {
                    socket.connect()
                    val input = socket.inputStream
                    val output = socket.outputStream
                    fun command(value: String): String {
                        output.write((value + "\r").encodeToByteArray())
                        output.flush()
                        val data = StringBuilder()
                        repeat(8192) {
                            val char = input.read()
                            check(char != -1) { "El adaptador cerró la conexión" }
                            if (char == '>'.code) return data.toString()
                            data.append(char.toChar())
                        }
                        error("Respuesta demasiado larga")
                    }
                    command("ATZ")
                    check(command("ATE0").contains("OK", ignoreCase = true))
                    check(command("ATH0").contains("OK", ignoreCase = true))
                    command("ATL0")
                    command("ATS0")
                    check(command("ATSP0").contains("OK", ignoreCase = true))
                    val response = command("03")
                    val protocol = command("ATDPN").trim().removePrefix("A").take(1)
                    continuation.resume(decode(response, can = protocol in listOf("6", "7", "8", "9")))
                } catch (failure: Exception) {
                    if (continuation.isActive) continuation.resumeWithException(failure)
                } finally {
                    runCatching { socket.close() }
                }
            }
        }
    }

    private fun decode(raw: String, can: Boolean): List<String> {
        val lines = raw.uppercase().lineSequence().map { it.trim().replace(" ", "") }.toList()
        val frames = lines.filter { it.startsWith("43") && it.length % 2 == 0 &&
            it.all { c -> c.isDigit() || c in 'A'..'F' } }
        if (frames.isEmpty() && lines.any { it == "NODATA" }) error("La centralita no respondió a la lectura de códigos")
        check(frames.isNotEmpty()) { "El adaptador devolvió un formato de respuesta incompatible" }
        return frames.flatMap { frame ->
            val start = if (can) 4 else 2
            require(frame.length >= start) { "Respuesta OBD-II incompleta" }
            val bytes = frame.drop(start)
            val limit = if (can) frame.substring(2, 4).toInt(16) else bytes.length / 4
            bytes.chunked(4).take(limit).filter { it.length == 4 && it != "0000" }.map {
                val n = it.toInt(16)
                "${"PCBU"[n shr 14]}${n shr 12 and 3}${it.takeLast(3)}"
            }
        }.distinct()
    }
}
