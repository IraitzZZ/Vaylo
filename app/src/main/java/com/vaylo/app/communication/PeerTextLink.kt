package com.vaylo.app.communication

import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// One full-duplex link. The protocol marker checks compatibility, not identity.
internal class PeerTextLink(
    private val interfaceName: String,
    private val owner: Boolean,
    private val ownerAddress: InetAddress?,
    private val onConnected: () -> Unit,
    private val onReceived: (String) -> Unit,
    private val onSent: () -> Unit,
    private val onClosed: () -> Unit,
) : Closeable {
    private val workers = Executors.newFixedThreadPool(2)
    private val lock = Any()
    private var endpoint: Closeable? = null
    @Volatile private var closed = false
    @Volatile private var output: DataOutputStream? = null

    fun start() {
        workers.execute {
            runIo {
                val localAddress = interfaceAddress()
                val socket = if (owner) accept(localAddress) else connect(localAddress)
                socket.keepAlive = true
                socket.soTimeout = 5_000
                val input = DataInputStream(socket.getInputStream())
                val writer = DataOutputStream(socket.getOutputStream())
                writer.writeInt(PROTOCOL_MARKER)
                writer.flush()
                if (input.readInt() != PROTOCOL_MARKER) throw IOException("Incompatible peer")
                socket.soTimeout = 0
                output = writer
                onConnected()

                while (!closed) {
                    val size = input.readUnsignedShort()
                    if (size !in 1..MAX_MESSAGE_BYTES) throw IOException("Invalid message size")
                    val bytes = ByteArray(size)
                    input.readFully(bytes)
                    val message = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
                    onReceived(message)
                }
            }
        }
    }

    // Called on the main thread. The session allows only one pending write.
    fun send(message: String): Boolean {
        val writer = output ?: return false
        val bytes = message.toByteArray(Charsets.UTF_8)
        if (closed || bytes.size !in 1..MAX_MESSAGE_BYTES) return false
        workers.execute {
            runIo {
                writer.writeShort(bytes.size)
                writer.write(bytes)
                writer.flush()
                onSent()
            }
        }
        return true
    }

    override fun close() {
        synchronized(lock) {
            closed = true
            output = null
            runCatching { endpoint?.close() }
            endpoint = null
        }
        workers.shutdownNow()
    }

    private fun replaceEndpoint(next: Closeable) {
        synchronized(lock) {
            if (closed) {
                runCatching { next.close() }
                throw IOException("Link closed")
            }
            runCatching { endpoint?.close() }
            endpoint = next
        }
    }

    private fun interfaceAddress(): Inet4Address {
        // The system can announce the group shortly before the interface has its address.
        repeat(16) {
            val address = NetworkInterface.getByName(interfaceName)?.inetAddresses
                ?.toList()?.filterIsInstance<Inet4Address>()?.firstOrNull { !it.isLoopbackAddress }
            if (address != null) return address
            Thread.sleep(250)
        }
        throw IOException("Wi-Fi Direct interface has no IPv4 address")
    }

    private fun accept(localAddress: InetAddress): Socket {
        val server = ServerSocket()
        replaceEndpoint(server)
        server.reuseAddress = true
        server.bind(InetSocketAddress(localAddress, PORT), 1)
        server.soTimeout = 20_000
        return server.accept().also(::replaceEndpoint)
    }

    private fun connect(localAddress: InetAddress): Socket {
        val address = ownerAddress as? Inet4Address ?: throw IOException("No owner address")
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(18)
        do {
            val socket = Socket()
            replaceEndpoint(socket)
            try {
                socket.bind(InetSocketAddress(localAddress, 0))
                socket.connect(InetSocketAddress(address, PORT), 1_500)
                return socket
            } catch (failure: IOException) {
                if (closed || System.nanoTime() >= deadline) throw failure
                Thread.sleep(300)
            }
        } while (!closed)
        throw IOException("Link closed")
    }

    private fun runIo(block: () -> Unit) {
        try {
            block()
        } catch (_: IOException) {
            if (!closed) onClosed()
        } catch (_: SecurityException) {
            if (!closed) onClosed()
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private companion object {
        const val PORT = 45473
        const val PROTOCOL_MARKER = 0x56415931
        const val MAX_MESSAGE_BYTES = 512
    }
}
