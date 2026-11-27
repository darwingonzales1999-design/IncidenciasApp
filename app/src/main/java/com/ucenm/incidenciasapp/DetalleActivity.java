package com.ucenm.incidenciasapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.repository.ApiError;
import com.ucenm.incidenciasapp.repository.IncidenciaRepository;
import com.ucenm.incidenciasapp.repository.ResultCallback;
import com.ucenm.incidenciasapp.ui.Estados;
import com.ucenm.incidenciasapp.ui.Extras;
import com.ucenm.incidenciasapp.ui.Formato;

import retrofit2.Call;

public class DetalleActivity extends AppCompatActivity {

    private final IncidenciaRepository repo = IncidenciaRepository.getInstance();

    private int id;
    private Incidencia actual;
    private boolean modoVolver = false;

    private ProgressBar progress;
    private View contenido;
    private View error;
    private TextView tvError;
    private Button btnReintentar;
    private Button btnEditar;
    private Button btnEliminar;
    private TextView tvTitulo;
    private TextView tvEstado;
    private TextView tvDepartamento;
    private TextView tvFecha;
    private TextView tvDescripcion;

    private Call<?> llamada;

    private final ActivityResultLauncher<Intent> lanzadorEditar = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK) {
                    Intent datos = resultado.getData();
                    if (datos != null && datos.hasExtra(Extras.MENSAJE)) {
                        Toast.makeText(this, datos.getStringExtra(Extras.MENSAJE),
                                Toast.LENGTH_SHORT).show();
                    }
                    setResult(RESULT_OK);
                    cargar();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle);

        id = getIntent().getIntExtra(Extras.ID, -1);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        progress = findViewById(R.id.progress);
        contenido = findViewById(R.id.contenido);
        error = findViewById(R.id.error);
        tvError = findViewById(R.id.tvError);
        btnReintentar = findViewById(R.id.btnReintentar);
        btnEditar = findViewById(R.id.btnEditar);
        btnEliminar = findViewById(R.id.btnEliminar);
        tvTitulo = findViewById(R.id.tvTitulo);
        tvEstado = findViewById(R.id.tvEstado);
        tvDepartamento = findViewById(R.id.tvDepartamento);
        tvFecha = findViewById(R.id.tvFecha);
        tvDescripcion = findViewById(R.id.tvDescripcion);

        btnReintentar.setOnClickListener(v -> {
            if (modoVolver) finish(); else cargar();
        });
        btnEditar.setOnClickListener(v -> {
            Intent intent = new Intent(this, FormularioActivity.class);
            intent.putExtra(Extras.ID, id);
            lanzadorEditar.launch(intent);
        });
        btnEliminar.setOnClickListener(v -> confirmarEliminacion());

        cargar();
    }

    private void cargar() {
        mostrarCargando();
        llamada = repo.obtener(id, new ResultCallback<Incidencia>() {
            @Override
            public void onSuccess(Incidencia i) {
                actual = i;
                tvTitulo.setText(i.getTitulo());
                tvEstado.setText(Estados.etiqueta(i.getEstado()));
                tvEstado.setTextColor(Estados.color(i.getEstado()));
                tvDepartamento.setText(i.getDepartamentoNombre() != null
                        ? i.getDepartamentoNombre() : "Departamento " + i.getDepartamentoId());
                tvFecha.setText("Reportada el " + Formato.fecha(i.getFechaReporte()));
                tvDescripcion.setText(i.getDescripcion());
                progress.setVisibility(View.GONE);
                error.setVisibility(View.GONE);
                contenido.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(ApiError e) {
                tvError.setText(e.getMensaje());
                modoVolver = e.getTipo() == ApiError.Tipo.NO_ENCONTRADO;
                btnReintentar.setText(modoVolver ? "Volver" : "Reintentar");
                if (modoVolver) setResult(RESULT_OK);
                progress.setVisibility(View.GONE);
                contenido.setVisibility(View.GONE);
                error.setVisibility(View.VISIBLE);
            }
        });
    }

    private void mostrarCargando() {
        progress.setVisibility(View.VISIBLE);
        contenido.setVisibility(View.GONE);
        error.setVisibility(View.GONE);
    }

    private void confirmarEliminacion() {
        if (actual == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Eliminar incidencia")
                .setMessage("¿Seguro que quieres eliminar \"" + actual.getTitulo()
                        + "\"? Esta acción no se puede deshacer.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialogo, which) -> eliminar())
                .show();
    }

    private void eliminar() {
        habilitarBotones(false);
        progress.setVisibility(View.VISIBLE);
        llamada = repo.eliminar(id, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void ignorado) {
                Intent resultado = new Intent().putExtra(Extras.MENSAJE, "Incidencia eliminada");
                setResult(RESULT_OK, resultado);
                finish();
            }

            @Override
            public void onError(ApiError e) {
                progress.setVisibility(View.GONE);
                habilitarBotones(true);
                if (e.getTipo() == ApiError.Tipo.NO_ENCONTRADO) {
                    // Ya la había borrado otra persona: cerramos y la lista se refresca.
                    setResult(RESULT_OK);
                    new AlertDialog.Builder(DetalleActivity.this)
                            .setTitle(e.getTitulo())
                            .setMessage(e.getMensaje())
                            .setCancelable(false)
                            .setPositiveButton("Aceptar", (d, w) -> finish())
                            .show();
                    return;
                }
                AlertDialog.Builder dialogo = new AlertDialog.Builder(DetalleActivity.this)
                        .setTitle(e.getTitulo())
                        .setMessage(e.getMensaje())
                        .setPositiveButton("Aceptar", null);
                if (e.permiteReintento()) {
                    dialogo.setNeutralButton("Reintentar", (d, w) -> eliminar());
                }
                dialogo.show();
            }
        });
    }

    private void habilitarBotones(boolean habilitados) {
        btnEditar.setEnabled(habilitados);
        btnEliminar.setEnabled(habilitados);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamada != null) llamada.cancel();
    }
}
