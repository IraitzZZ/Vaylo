package com.vaylo.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.vaylo.app.communication.mesh.meshAlias
import com.vaylo.app.communication.voice.GroupVoiceState
import com.vaylo.app.communication.voice.VoiceGroup
import com.vaylo.app.communication.voice.VoiceMember
import com.vaylo.app.communication.voice.VoicePhase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalTestApi::class)
class OnboardingTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun skipAndReopenFromSession() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNodeWithText("Crear grupo").assertExists()
        assertTrue(ui.activity.getSharedPreferences("vaylo", 0).getBoolean("tourSeen", false))
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Saltar").assertDoesNotExist()
        ui.onNodeWithText("Sesión").performClick()
        ui.onNodeWithText("Repetir recorrido guiado").performScrollTo().performClick()
        ui.onNodeWithText("1 de 7").assertExists()
    }

    @Test fun finishTourAndNavigate() {
        ui.onNodeWithText("Siguiente").performClick()
        ui.onNodeWithText("Atrás").performClick()
        repeat(6) {
            ui.onNodeWithText("Siguiente").performClick()
            ui.onNodeWithText("${it + 2} de 7").assertExists()
        }
        ui.onNodeWithText("Batería en segundo plano").assertIsDisplayed()
        ui.onNodeWithText("Empezar").performClick()
        assertTrue(ui.activity.getSharedPreferences("vaylo", 0).getBoolean("tourSeen", false))
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Saltar").assertDoesNotExist()
        ui.onNodeWithText("Rutas").performClick()
        ui.onNodeWithText("Nueva ruta").performClick()
        ui.onNodeWithText("Nombre").performTextInput("Costa")
        ui.onNodeWithText("Una parada por línea").performTextInput("Bilbao\nGetxo")
        ui.onNodeWithText("Guardar").performScrollTo().performClick()
        ui.onNodeWithText("Garaje").performClick()
        ui.onNodeWithText("Nuevo vehículo").assertExists()
        ui.onNodeWithText("Avisos").performClick()
        ui.onNodeWithText("Compartir aviso").assertIsNotEnabled()
        ui.onNodeWithText("Rutas").performClick()
        ui.onNodeWithText("Costa").assertExists()
    }

    @Test fun compactNavigationOpensVoiceAndItsTools() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNodeWithText("Voz").performClick()
        ui.onNodeWithText("Voz de ruta").assertIsDisplayed().performClick()
        ui.onNodeWithText("Crear grupo o usar una invitación").assertIsDisplayed()
        ui.onNodeWithContentDescription("Volver al grupo").performClick()
        ui.onNodeWithText("Pendientes").performClick()
        ui.onNodeWithText("Mensajes diferidos").assertIsDisplayed()

        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Mensajes diferidos").assertIsDisplayed()
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.onNodeWithText("Voz de ruta").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1000dp-h640dp-land")
    fun wideLayoutKeepsToolsVisibleWhileBrowsing() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNode(hasText("Grupo", substring = false) and hasText("Sin grupo", substring = false) and hasClickAction()).performClick()
        ui.onNode(hasText("Compañeros") and hasClickAction()).assertIsDisplayed().performClick()
        ui.onNodeWithText("Posición en la ruta").assertIsDisplayed()
        ui.onNode(hasText("Pendientes") and hasClickAction()).assertIsDisplayed()

        ui.onNodeWithText("Rutas").performClick()
        ui.onNode(hasText("Planificar") and hasClickAction()).assertIsDisplayed().performClick()
        ui.onNode(hasText("Diario") and hasClickAction()).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w780dp-h360dp-land")
    fun drivingModeShowsMapAndLiveVoiceRoster() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNodeWithText("Modo conducción").performScrollTo().performClick()
        ui.onNodeWithText("© OpenStreetMap · OSRM").assertIsDisplayed()
        ui.onNodeWithText("Canal inactivo").assertIsDisplayed()

        val participant = UUID.randomUUID()
        ui.runOnIdle {
            val activity = ui.activity
            assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, activity.requestedOrientation)
            assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
            VoiceGroup.get(activity).publish(GroupVoiceState(
                phase = VoicePhase.Running,
                members = listOf(VoiceMember(participant, micMuted = true)),
            ))
        }
        ui.onNodeWithText("2 en el canal").assertIsDisplayed()
        ui.onNodeWithText(meshAlias(participant)).assertIsDisplayed()
        ui.onNodeWithContentDescription("Micrófono silenciado").assertIsDisplayed()
        ui.runOnIdle { VoiceGroup.get(ui.activity).publish(GroupVoiceState()) }
        ui.onNodeWithText(meshAlias(participant)).assertDoesNotExist()

        ui.onNodeWithContentDescription("Finalizar y guardar salida").performClick()
        ui.onNodeWithText("Salida guardada").assertIsDisplayed()
        ui.onNodeWithText("Compartir imagen").assertIsDisplayed()
        ui.runOnIdle {
            val payload = ui.activity.getSharedPreferences("vaylo", 0).getString("book", null)!!
            val ride = RideBook.decode(payload).motorcycleRides.single()
            assertEquals(0, ride.distanceMeters)
        }
        ui.onNodeWithText("Cerrar").performClick()
        ui.runOnIdle {
            assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, ui.activity.requestedOrientation)
            assertTrue(ui.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON == 0)
        }
    }

    @Test fun setupRequestsAndroidPermissionsAndChecksBatteryExemption() {
        repeat(5) { ui.onNodeWithText("Siguiente").performClick() }
        ui.onNodeWithText("Permisos de Vaylo").assertIsDisplayed()
        ui.onNodeWithText("Permitir dispositivos cercanos").performScrollTo().performClick()
        ui.runOnIdle {
            val shadow = shadowOf(ui.activity)
            val requested = shadow.lastRequestedPermission
            assertTrue(Manifest.permission.NEARBY_WIFI_DEVICES in requested.requestedPermissions)
            shadowOf(ui.activity.application).grantPermissions(*requested.requestedPermissions)
            ui.activity.activityResultRegistry.dispatchResult(
                requested.requestCode, requested.requestedPermissions.associateWith { true },
            )
        }
        ui.onNodeWithText("Concedido").assertExists()
        ui.onNodeWithText("Siguiente").performClick()
        ui.onNodeWithText("Solicitar uso sin restricciones").performScrollTo().performClick()
        ui.runOnIdle {
            val activity = ui.activity
            val shadow = shadowOf(activity)
            val request = shadow.nextStartedActivityForResult.intent
            assertEquals(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, request.action)
            assertEquals(activity.packageName, request.data?.schemeSpecificPart)
            shadowOf(activity.getSystemService(PowerManager::class.java))
                .setIgnoringBatteryOptimizations(activity.packageName, true)
            shadow.receiveResult(request, Activity.RESULT_OK, Intent())
        }
        ui.onNodeWithText("Exención activa").assertExists()
    }

    @Test fun profileShowsSharedGarageAndKeepsRideStatsAfterRecreation() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNodeWithContentDescription("Abrir perfil").performClick()
        profileScrollTo("Añadir vehículo").performClick()
        profileScrollTo("Marca y modelo").performTextInput("Tracer")
        profileScrollTo("Kilometraje actual").performTextInput("500")
        profileScrollTo("Añadir al garaje").performClick()

        profileScrollTo("Registrar salida en moto").performClick()
        profileScrollTo("Distancia en km (opcional)").performTextInput("42")
        profileScrollTo("Guardar salida").performClick()
        ui.activityRule.scenario.recreate()

        profileScrollTo("Salidas en moto").assertIsDisplayed()
        ui.onNodeWithText("1").assertExists()
        ui.onNodeWithText("42").assertExists()
        profileScrollTo("Abrir garaje").performClick()
        ui.onNodeWithText("Tracer").assertExists()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun profilePhotoCanBeReopenedAndRemoved() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNodeWithContentDescription("Abrir perfil").performClick()
        val addPhoto = ui.onNodeWithText("Añadir foto")
        ui.waitUntil(10_000) {
            addPhoto.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) == null
        }
        addPhoto.performClick()
        val source = File(ui.activity.cacheDir, "photo-sample.png")
        source.outputStream().use {
            Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        ui.runOnIdle {
            val shadow = shadowOf(ui.activity)
            val request = shadow.nextStartedActivityForResult.intent
            val uri = Uri.parse("content://vaylo.test/profile-photo")
            shadowOf(ui.activity.contentResolver).registerInputStreamSupplier(uri) { source.inputStream() }
            shadow.receiveResult(request, Activity.RESULT_OK, Intent().setData(uri))
        }
        ui.waitUntilAtLeastOneExists(hasText("Cambiar foto") or hasText("No se pudo actualizar la foto. Inténtalo otra vez."), 10_000)
        ui.onNodeWithText("Cambiar foto").assertIsDisplayed()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Cambiar foto").assertIsDisplayed()
        ui.onNodeWithText("Quitar foto").performClick()
        ui.waitUntilAtLeastOneExists(hasText("Añadir foto"), 10_000)
        assertTrue(source.isFile)
    }

    private fun profileScrollTo(label: String): SemanticsNodeInteraction {
        ui.onNode(hasScrollAction()).performScrollToNode(hasText(label))
        return ui.onNodeWithText(label)
    }

    @Test fun garageShowsDueMaintenanceAfterOdometerUpdate() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNodeWithText("Garaje").performClick()
        ui.onNodeWithText("Marca y modelo").performTextInput("Moto")
        ui.onNodeWithText("Kilometraje actual").performTextInput("500")
        ui.onNodeWithText("Añadir al garaje").performScrollTo().performClick()
        ui.onNodeWithText("Registrar revisión").performScrollTo().performClick()
        ui.onNodeWithText("Trabajo realizado").performTextInput("Aceite")
        ui.onNodeWithText("Próxima revisión en el km (opcional)").performTextInput("1000")
        ui.onNodeWithText("Guardar revisión").performScrollTo().performClick()
        ui.onNodeWithText("Kilómetros").performTextReplacement("1000")
        ui.onNodeWithText("Actualizar kilometraje").performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Pendiente · Aceite · 1000 km").assertExists()
    }
}
