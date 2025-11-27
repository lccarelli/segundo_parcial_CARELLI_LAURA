/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controlador;

import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

public class ControladorTicket {

    @FXML
    private TextArea txtTicket;

    private boolean confirmado = false;

    public void setContenidoTicket(String contenido) {
        txtTicket.setText(contenido);
    }

    public boolean isConfirmado() {
        return confirmado;
    }

    @FXML
    private void onConfirmar() {
        confirmado = true;
        cerrarVentana();
    }

    @FXML
    private void onCancelar() {
        confirmado = false;
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtTicket.getScene().getWindow();
        stage.close();
    }
}

