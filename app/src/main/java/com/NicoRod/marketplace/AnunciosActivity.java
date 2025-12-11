package com.NicoRod.marketplace;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.AutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

import com.NicoRod.marketplace.adapter.ProductoAdapter;
import com.NicoRod.marketplace.model.Producto;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AnunciosActivity extends AppCompatActivity {
    private static final String TAG = "AnunciosActivity";
    // Vistas y Componentes
    private RecyclerView rvMisAnuncios;
    private TextView tvNoAnuncios;
    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference productosRef;
    private List<Producto> listaProductos;
    private ProductoAdapter productoAdapter;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_anuncios);
        // 1. Inicializar Vistas
        rvMisAnuncios = findViewById(R.id.rv_mis_productos);
        tvNoAnuncios = findViewById(R.id.tv_no_anuncios);
        // 2. Inicializar Firebase
        mAuth = FirebaseAuth.getInstance();
        productosRef = FirebaseDatabase.getInstance().getReference("productos");
        // 3. Configurar RecyclerView
        listaProductos = new ArrayList<>();
        productoAdapter = new ProductoAdapter(this, listaProductos);
        // Configuración del LayoutManager para que sepa dibujar los ítems
        rvMisAnuncios.setLayoutManager(new LinearLayoutManager(this));
        rvMisAnuncios.setAdapter(productoAdapter);
        productoAdapter.setMostrarBtnOpciones(true);
        productoAdapter.setOnOpcionesClickListener(producto -> mostrarOpcionesProducto(producto));
        productoAdapter.setOnProductoLongClickListener(producto -> mostrarOpcionesProducto(producto));
        // 4. Cargar los anuncios
        cargarMisAnuncios();
        // Configurar el botón de retroceso si lo tienes en el layout
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }
    private void confirmarEliminar(Producto producto) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar anuncio")
                .setMessage("¿Desea eliminar este anuncio?")
                .setPositiveButton("Eliminar", (d, w) -> {
                    if (producto.getId() != null) {
                        productosRef.child(producto.getId()).removeValue()
                                .addOnSuccessListener(a -> Toast.makeText(this, "Anuncio eliminado", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(this, "Error al eliminar", Toast.LENGTH_LONG).show());
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
    private void mostrarOpcionesProducto(Producto producto) {
        String[] opciones = new String[]{"Editar","Eliminar"};
        new AlertDialog.Builder(this)
                .setTitle("Acciones del anuncio")
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) {
                        mostrarDialogoEditar(producto);
                    } else if (which == 1) {
                        confirmarEliminar(producto);
                    }
                })
                .show();
    }
    private void mostrarDialogoEditar(Producto producto) {
        View view = getLayoutInflater().inflate(R.layout.dialog_editar_producto, null);
        TextInputEditText etNombre = view.findViewById(R.id.et_edit_nombre);
        TextInputEditText etMarca = view.findViewById(R.id.et_edit_marca);
        TextInputEditText etPrecio = view.findViewById(R.id.et_edit_precio);
        TextInputEditText etDireccion = view.findViewById(R.id.et_edit_direccion);
        TextInputEditText etDescripcion = view.findViewById(R.id.et_edit_descripcion);
        AutoCompleteTextView spCategoria = view.findViewById(R.id.spinner_edit_categoria);
        AutoCompleteTextView spCondicion = view.findViewById(R.id.spinner_edit_condicion);
        etNombre.setText(producto.getNombre());
        etMarca.setText(producto.getMarca());
        etPrecio.setText(String.valueOf(producto.getPrecio()));
        etDireccion.setText(producto.getDireccion());
        etDescripcion.setText(producto.getDescripcion());
        ArrayAdapter<String> adaptadorCat = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, Constantes.categorias);
        spCategoria.setAdapter(adaptadorCat);
        spCategoria.setText(producto.getCategoria(), false);
        ArrayAdapter<String> adaptadorCon = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, Constantes.condiciones);
        spCondicion.setAdapter(adaptadorCon);
        spCondicion.setText(producto.getCondicion(), false);
        new AlertDialog.Builder(this)
                .setTitle("Editar anuncio")
                .setView(view)
                .setPositiveButton("Guardar", (d, w) -> {
                    String nombre = etNombre.getText().toString().trim();
                    String marca = etMarca.getText().toString().trim();
                    String precioStr = etPrecio.getText().toString().trim();
                    String direccion = etDireccion.getText().toString().trim();
                    String descripcion = etDescripcion.getText().toString().trim();
                    String categoria = spCategoria.getText().toString().trim();
                    String condicion = spCondicion.getText().toString().trim();
                    if (nombre.isEmpty() || marca.isEmpty() || categoria.isEmpty() || condicion.isEmpty() || direccion.isEmpty() || descripcion.length() < 10) {
                        Toast.makeText(this, "Complete todos los campos correctamente.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    double precio = producto.getPrecio();
                    try { precio = Double.parseDouble(precioStr.replace(",",".")); } catch (Exception ignored) {}
                    java.util.Map<String,Object> updates = new java.util.HashMap<>();
                    updates.put("nombre", nombre);
                    updates.put("marca", marca);
                    updates.put("precio", precio);
                    updates.put("direccion", direccion);
                    updates.put("descripcion", descripcion);
                    updates.put("categoria", categoria);
                    updates.put("condicion", condicion);
                    if (producto.getId() != null) {
                        productosRef.child(producto.getId()).updateChildren(updates)
                                .addOnSuccessListener(a -> Toast.makeText(this, "Anuncio actualizado", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(this, "Error al actualizar", Toast.LENGTH_LONG).show());
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
    private void cargarMisAnuncios() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        // 1. Verificar autenticación
        if (currentUser == null) {
            Log.w(TAG, "Usuario no autenticado. No se pueden cargar anuncios.");
            mostrarMensajeNoAnuncios(true);
            return;
        }
        final String userId = currentUser.getUid();
        Log.d(TAG, "Iniciando carga de anuncios para el usuario ID: " + userId);
        // 2. CREAR LA CONSULTA FILTRADA: Ordena por vendedorId e iguala al ID del usuario
        Query queryMisAnuncios = productosRef.orderByChild("vendedorId").equalTo(userId);
        queryMisAnuncios.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // Usamos una lista temporal para recopilar los productos
                List<Producto> productosCargados = new ArrayList<>();
                if (snapshot.exists()) {
                    for (DataSnapshot productoSnapshot : snapshot.getChildren()) {
                        Producto producto = productoSnapshot.getValue(Producto.class);
                        if (producto != null) {
                            // Asigna la clave del producto como su ID
                            producto.setId(productoSnapshot.getKey());
                            productosCargados.add(producto);
                        }
                    }
                }
                // 3. Actualizar UI
                if (productosCargados.isEmpty()) {
                    mostrarMensajeNoAnuncios(true);
                } else {
                    mostrarMensajeNoAnuncios(false);
                }
                productoAdapter.actualizarProductos(productosCargados);
                Log.d(TAG, "Anuncios cargados: " + productosCargados.size());
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Fallo al leer anuncios: " + error.getMessage());
                Toast.makeText(AnunciosActivity.this, "Error: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
                mostrarMensajeNoAnuncios(true);
            }
        });
    }
    private void mostrarMensajeNoAnuncios(boolean mostrar) {
        if (mostrar) {
            tvNoAnuncios.setVisibility(View.VISIBLE);
            rvMisAnuncios.setVisibility(View.GONE);
        } else {
            tvNoAnuncios.setVisibility(View.GONE);
            rvMisAnuncios.setVisibility(View.VISIBLE);
        }
    }
}