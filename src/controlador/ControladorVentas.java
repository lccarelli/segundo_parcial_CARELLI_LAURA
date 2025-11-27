package controlador;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Region;
import modelo.ItemCarrito;
import modelo.Producto;

import java.io.*;
import java.util.List;
import java.util.Locale;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ControladorVentas {

    private static final String NOMBRE_TICKET = "ticket.txt";
    // tabla productos
    @FXML
    private TableView<Producto> tablaProductos;
    @FXML
    private TableColumn<Producto, String> colProdNombre;
    @FXML
    private TableColumn<Producto, Double> colProdPrecio;
    @FXML
    private TableColumn<Producto, Integer> colProdStock;
    // campo cantidad
    @FXML
    private Spinner<Integer> spCantidad;
    // carrito
    @FXML
    private ListView<ItemCarrito> listaCarritoView;
    // mensajes y total
    @FXML
    private Label lblMensaje;
    @FXML
    private Label lblTotal;
    private final ObservableList<Producto> listaProductos =
            FXCollections.observableArrayList();
    private final ObservableList<ItemCarrito> listaCarrito =
            FXCollections.observableArrayList();
    
    @FXML
    private void initialize() {
        configurarColumnas();

        tablaProductos.setItems(listaProductos);
        listaCarritoView.setItems(listaCarrito);

        if (spCantidad != null) {
                SpinnerValueFactory<Integer> valueFactory =
                        new SpinnerValueFactory.IntegerSpinnerValueFactory(1, Integer.MAX_VALUE, 1, 1);
                spCantidad.setValueFactory(valueFactory);
                spCantidad.setEditable(false);
        }
        actualizarTotal();
    }

    private void configurarColumnas() {
        colProdNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colProdPrecio.setCellValueFactory(new PropertyValueFactory<>("precio"));
        colProdStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
    }

    
    // botones 

    @FXML
    private void onCargarProductos() {
        limpiarMensaje();
        boolean ok = cargarProductosDesdeArchivo();
        if (ok) {
            tablaProductos.refresh();
            mostrarOk("Productos cargados desde el archivo.");
        } else {
            mostrarError("No se pudieron cargar los productos desde el archivo.");
        }
    }

    @FXML
    private void onAgregarAlCarrito() {
        limpiarMensaje();

        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Seleccioná un producto de la lista.");
            return;
        }

        if (spCantidad == null || spCantidad.getValue() == null) {
            mostrarError("La cantidad no es válida.");
            return;
        }

        int cantidad = spCantidad.getValue();

        if (cantidad <= 0) {
            mostrarError("La cantidad debe ser mayor que cero.");
            return;
        }

        if (seleccionado.getStock() < cantidad) {
            mostrarError("No hay stock suficiente. Disponible: " + seleccionado.getStock());
            return;
        }

        seleccionado.setStock(seleccionado.getStock() - cantidad);
        tablaProductos.refresh();

        ItemCarrito existente = null;
        for (ItemCarrito item : listaCarrito) {
            if (item.getProducto() == seleccionado) {
                existente = item;
                break;
            }
        }

        if (existente != null) {
            existente.setCantidad(existente.getCantidad() + cantidad);
        } else {
            listaCarrito.add(new ItemCarrito(seleccionado, cantidad));
        }

        listaCarritoView.refresh();
        actualizarTotal();
        mostrarOk("Producto agregado al carrito.");

        // resetea la cantidad
        if (spCantidad.getValueFactory() != null) {
            spCantidad.getValueFactory().setValue(1);
        }
    }

    @FXML
    private void onConfirmarCompra() {
        limpiarMensaje();

        if (listaCarrito.isEmpty()) {
            mostrarError("El carrito está vacío. No hay nada para comprar.");
            return;
        }

        String contenidoTicket = generarTextoTicket();
        boolean confirmado = mostrarVentanaTicket(contenidoTicket);

        if (!confirmado) {
            mostrarOk("Compra no confirmada.");
            return;
        }

        try (PrintWriter out = new PrintWriter(new FileWriter(NOMBRE_TICKET))) {
            out.print(contenidoTicket);
        } catch (IOException e) {
            mostrarError("Error al guardar el ticket: " + e.getMessage());
            return;
        }

        listaCarrito.clear();
        listaCarritoView.refresh();
        actualizarTotal();

        mostrarOk("Compra confirmada. Ticket guardado en " + NOMBRE_TICKET + ".");
    }

    //boton que muestra el ticket por pantalla
    @FXML
    private void onVerTicket() {
        limpiarMensaje();

        String contenido = leerTicketComoTexto();
        if (contenido == null) {
            mostrarError("No se pudo leer el ticket (¿ya generaste uno?).");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Ticket de compra");
        alert.setHeaderText("Contenido de " + NOMBRE_TICKET);

        TextArea textArea = new TextArea(contenido);
        textArea.setEditable(false);
        textArea.setWrapText(false);
        textArea.setPrefWidth(500);
        textArea.setPrefHeight(300);

        alert.getDialogPane().setContent(textArea);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    // calculos - mensajes - ticket

    private double calcularTotal() {
        double total = 0.0;
        for (ItemCarrito item : listaCarrito) {
            total += item.getSubtotal();
        }
        return total;
    }

    private void actualizarTotal() {
        double total = calcularTotal();
        lblTotal.setText(String.format(Locale.US, "%.2f", total));
    }

    private void mostrarOk(String mensaje) {
        lblMensaje.setText(mensaje);
        lblMensaje.getStyleClass().removeAll("ok", "error");
        lblMensaje.getStyleClass().add("ok");
    }

    private void mostrarError(String mensaje) {
        lblMensaje.setText(mensaje);
        lblMensaje.getStyleClass().removeAll("ok", "error");
        lblMensaje.getStyleClass().add("error");

        mostrarPopup("Error", mensaje, Alert.AlertType.ERROR);
    }

    private void limpiarMensaje() {
        lblMensaje.setText("");
        lblMensaje.getStyleClass().removeAll("ok", "error");
    }
    
    private boolean cargarProductosDesdeArchivo() {
        listaProductos.clear();
        
        try (InputStream is = getClass().getResourceAsStream("productos.dat")) {
            if (is == null) {
                System.out.println("No se encontró productos.dat en el paquete controlador");
                return false;
            }

            try (ObjectInputStream ois = new ObjectInputStream(is)) {
                @SuppressWarnings("unchecked")
                List<Producto> productos = (List<Producto>) ois.readObject();
                listaProductos.addAll(productos);
            }

            return true;

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Error leyendo productos.dat: " + e.getMessage());
            return false;
        }
    }

    private String leerTicketComoTexto() {
        File file = new File(NOMBRE_TICKET);
        if (!file.exists()) {
            return null;
        }

        StringBuilder sb = new StringBuilder();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                sb.append(linea).append(System.lineSeparator());
            }
        } catch (IOException e) {
            System.out.println("Error leyendo ticket: " + e.getMessage());
            return null;
        }

        return sb.toString();
    }
    
    private boolean mostrarVentanaTicket(String contenidoTicket) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/vista/ticket.fxml"));
            Parent root = loader.load();

            ControladorTicket controladorTicket = loader.getController();
            controladorTicket.setContenidoTicket(contenidoTicket);

            Stage stage = new Stage();
            stage.setTitle("Previsualización del ticket");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            return controladorTicket.isConfirmado();

        } catch (IOException e) {
            System.out.println("Error al mostrar ventana de ticket: " + e.getMessage());
            return false;
        }
    }

    private String generarTextoTicket() {
        StringBuilder sb = new StringBuilder();

        sb.append("TICKET DE COMPRA").append(System.lineSeparator());
        sb.append("-----------------------------").append(System.lineSeparator());
        sb.append("Detalle:").append(System.lineSeparator()).append(System.lineSeparator());

        for (ItemCarrito item : listaCarrito) {
            sb.append(String.format(
                    Locale.US,
                    "%d x %s (%.2f c/u)  ->  %.2f%n",
                    item.getCantidad(),
                    item.getNombre(),
                    item.getPrecio(),
                    item.getSubtotal()
            ));
        }

        sb.append(System.lineSeparator());
        sb.append("-----------------------------").append(System.lineSeparator());
        sb.append(String.format(Locale.US, "TOTAL: %.2f%n", calcularTotal()));

        return sb.toString();
    }
    
    private void mostrarPopup(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(titulo);
        alert.setContentText(mensaje);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

}
