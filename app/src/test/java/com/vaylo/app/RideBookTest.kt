package com.vaylo.app

import com.vaylo.app.communication.RideMessage
import com.vaylo.app.communication.appendMessage
import com.vaylo.app.communication.mesh.MeshRelay
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class RideBookTest {
    private val today = LocalDate.of(2026, 8, 1)
    private val service = ServiceEntry("Aceite", 500, today, 1000, today.plusMonths(1))

    @Test fun offlineDataSurvivesReopening() {
        val trip = Trip("Pirineos", listOf("Biescas", "Aínsa"))
        val bike = Vehicle("Moto", 600, listOf(service, service.copy(nextKm = null, nextDate = null)))
        val book = RideBook().save(bike).save(trip).save(trip.copy(visited = 1))
        assertEquals(book, RideBook.decode(book.encode()))
        assertEquals(1, book.trips.size)
        assertEquals(1, bike.reminders.size)
    }

    @Test fun rideStatsIncludeOptionalDistanceAndReadOlderBooks() {
        val oldBook = RideBook.decode("""{"trips":[],"garage":[{"id":"bike","name":"Moto","km":500,"history":[]}]}""")
        assertEquals("Moto", oldBook.garage.single().name)
        assertTrue(oldBook.motorcycleRides.isEmpty())
        val first = MotorcycleRide(1L, 42, "Moto")
        val second = MotorcycleRide(2L, null, null)
        val loaded = RideBook.decode(oldBook.record(first).record(first).record(second).encode())
        assertEquals(listOf(second, first), loaded.motorcycleRides)
        assertEquals(42L, loaded.recordedRideKm)
        assertEquals(oldBook.garage, loaded.garage)
    }

    @Test fun eitherThresholdActivatesReminder() {
        assertFalse(service.due(999, today))
        assertTrue(service.due(1000, today))
        assertTrue(service.due(600, today.plusMonths(1)))
        val updated = service.copy(task = "aceite", nextKm = null, nextDate = null)
        assertTrue(Vehicle("Moto", 600, listOf(updated, service)).reminders.isEmpty())
    }

    @Test fun receivedTripRequiresValidStops() {
        assertNull(Trip.parse("Ruta · Prueba · Inicio"))
        assertNull(Trip.parse("Ruta · Prueba · A → "))
        assertNull(Trip.parse("Ruta · Prueba · A → " + "x".repeat(120)))
        assertNull(Trip.parse("Ruta · Prueba · A → B\nC"))
    }

    @Test fun tripCrossesTheMeshOnlyOnce() {
        val trip = Trip("Costa", listOf("Laredo", "Santoña"))
        var bytes = byteArrayOf()
        val a = MeshRelay(UUID.randomUUID()) { _, msg -> bytes = msg.encode() }
        val b = MeshRelay(UUID.randomUUID()) { _, _ -> fail() }
        a.send(trip.message, listOf("b"))
        val received = b.receive(bytes, "a", listOf("a"))!!
        assertEquals(trip.message, Trip.parse(received.text)?.message)
        assertNull(b.receive(bytes, "a", listOf("a")))
    }

    @Test fun alertsExpireAndHistoryIsBounded() {
        val alert = RideMessage("Aviso · Obras · N-1", "A", true, 0)
        assertTrue(alert.isCurrentAlert(1799999))
        assertFalse(alert.isCurrentAlert(1800000))
        assertFalse(alert.copy(text = "Hola").isCurrentAlert(1))
        var history = listOf(alert)
        repeat(50) { history = history.appendMessage(RideMessage("Hola", "A", true)) }
        assertEquals(50, history.size)
        assertFalse(history.contains(alert))
    }

    @Test fun nearbyRouteTransferKeepsLongItineraryAndGuideProgress() {
        val trip = Trip("Escapada", List(20) { "Parada número ${it + 1}" }, visited = 8)
        val data = com.vaylo.app.communication.mesh.RouteTransfer(trip, "Vaylo guía").encode()
        val decoded = com.vaylo.app.communication.mesh.RouteTransfer.decode(data)!!
        assertEquals(trip.copy(id = decoded.trip.id), decoded.trip)
        assertEquals("Vaylo guía", decoded.guide)
        assertNull(com.vaylo.app.communication.mesh.RouteTransfer.decode(data.copyOf(data.size / 2)))
    }
}
