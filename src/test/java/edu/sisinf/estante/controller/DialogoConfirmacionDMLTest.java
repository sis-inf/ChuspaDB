package edu.sisinf.chuspadb.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DialogoConfirmacionDMLTest {

    @BeforeAll
    static void iniciarJavaFx() throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        try {
            Platform.startup(listo::countDown);
        } catch (IllegalStateException yaIniciado) {
            Platform.runLater(listo::countDown);
        }
        assertTrue(listo.await(10, TimeUnit.SECONDS));
    }

    private void verificarDialogo(String sql, boolean sinWhere) throws Exception {
        CompletableFuture<Void> futuro = new CompletableFuture<>();

        Platform.runLater(() -> {
            try {
                Method construir = DialogoConfirmacionDML.class
                        .getDeclaredMethod("construirDialogo", String.class);
                construir.setAccessible(true);

                Object configuracion = construir.invoke(null, sql);

                Method obtenerAlert = configuracion.getClass()
                        .getDeclaredMethod("alert");
                obtenerAlert.setAccessible(true);

                Alert alert = (Alert) obtenerAlert.invoke(configuracion);

                if (sinWhere) {
                    assertEquals(Alert.AlertType.ERROR, alert.getAlertType());
                    assertEquals(2, alert.getButtonTypes().size());

                    ButtonType confirmar = alert.getButtonTypes().get(0);
                    assertEquals("Ejecutar sin WHERE", confirmar.getText());
                    assertTrue(alert.getButtonTypes().contains(ButtonType.CANCEL));

                    Button aceptar = (Button) alert.getDialogPane()
                            .lookupButton(confirmar);
                    Button cancelar = (Button) alert.getDialogPane()
                            .lookupButton(ButtonType.CANCEL);

                    assertFalse(aceptar.isDefaultButton());
                    assertTrue(cancelar.isDefaultButton());
                } else {
                    assertEquals(List.of(ButtonType.OK, ButtonType.CANCEL),
                            alert.getButtonTypes());
                }

                futuro.complete(null);
            } catch (Throwable error) {
                futuro.completeExceptionally(error);
            }
        });

        futuro.get(10, TimeUnit.SECONDS);
    }

    @Test
    void deleteConWhereTieneBotonCancelar() throws Exception {
        verificarDialogo("DELETE FROM clientes WHERE id = 3", false);
    }

    @Test
    void deleteSinWhereConservaProteccionEspecial() throws Exception {
        verificarDialogo("DELETE FROM clientes", true);
    }

    @Test
    void updateSinWhereConservaProteccionEspecial() throws Exception {
        verificarDialogo("UPDATE clientes SET activo = 1", true);
    }

    @Test
    void updateConWhereConservaBotones() throws Exception {
        verificarDialogo("UPDATE clientes SET activo = 1 WHERE id = 3", false);
    }
}
