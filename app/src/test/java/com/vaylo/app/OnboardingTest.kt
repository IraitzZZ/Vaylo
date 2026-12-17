package com.vaylo.app

import androidx.compose.ui.test.*
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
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
        ui.onNodeWithText("1 de 5").assertExists()
    }

    @Test fun finishTourAndNavigate() {
        ui.onNodeWithText("Siguiente").performClick()
        ui.onNodeWithText("Atrás").performClick()
        repeat(4) {
            ui.onNodeWithText("Siguiente").performClick()
            ui.onNodeWithText("${it + 2} de 5").assertExists()
        }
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
        ui.onNodeWithText("Carretera").performClick()
        ui.onNodeWithText("Compartir aviso").assertIsNotEnabled()
        ui.onNodeWithText("Rutas").performClick()
        ui.onNodeWithText("Costa").assertExists()
    }

    @Test fun compactChannelMenuAndBackReturnToChat() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNodeWithText("Canales").performClick()
        ui.onNodeWithText("Bandeja de salida").performClick()
        ui.onNodeWithText("Mensajes diferidos").assertIsDisplayed()

        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Mensajes diferidos").assertIsDisplayed()
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.onNodeWithText("Chat del grupo").assertIsDisplayed()
        ui.onNodeWithText("Crear grupo").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1000dp-h640dp-land")
    fun wideLayoutKeepsToolsVisibleWhileBrowsing() {
        ui.onNodeWithText("Saltar").performClick()
        ui.onNode(hasText("Compañeros") and hasClickAction()).assertIsDisplayed().performClick()
        ui.onNodeWithText("Posición en la ruta").assertIsDisplayed()
        ui.onNode(hasText("Bandeja de salida") and hasClickAction()).assertIsDisplayed()

        ui.onNodeWithText("Rutas").performClick()
        ui.onNode(hasText("Planificar") and hasClickAction()).assertIsDisplayed().performClick()
        ui.onNode(hasText("Diario") and hasClickAction()).assertIsDisplayed()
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
