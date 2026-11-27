package com.ucenm.incidenciasapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.ucenm.incidenciasapp.model.Departamento;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.model.IncidenciaRequest;
import com.ucenm.incidenciasapp.repository.ApiError;
import com.ucenm.incidenciasapp.repository.IncidenciaRepository;
import com.ucenm.incidenciasapp.repository.ResultCallback;
import com.ucenm.incidenciasapp.ui.Estados;
import com.ucenm.incidenciasapp.ui.Extras;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;


public class FormularioActivity extends AppCompatActivity {


    private static final int TITULO_MIN = 5;
    private static final int TITULO_MAX = 150;
    private static final int DESCRIPCION_MIN = 10;
    private static final int DESCRIPCION_MAX = 1000;

    private final IncidenciaRepository repo = IncidenciaRepository.getInstance();

    private int id = -1;
    private boolean editando;

    private ProgressBar progress;
    private View contenido;
    private View error;
    private TextView tvError;
    private TextInputLayout tilTitulo;
    private TextInputLayout tilDescripcion;
    private TextInputEditText etTitulo;
    private TextInputEditText etDescripcion;
    private Spinner spDepartamento;
    private TextView tvErrorDepartamento;
    private View layoutEstado;
    private Spinner spEstado;
    private Button btnGuardar;

    private ArrayAdapter<Departamento> departamentoAdapter;
    private Call<?> llamada;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario);

        id = getIntent().getIntExtra(Extras.ID, -1);
        editando = id != -1;

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(editando ? "Editar incidencia" : "Nueva incidencia");
        toolbar.setNavigationOnClickListener(v -> finish());

        progress = findViewById(R.id.progress);
        contenido = findViewById(R.id.contenido);
        error = findViewById(R.id.error);
        tvError = findViewById(R.id.tvError);
        tilTitulo = findViewById(R.id.tilTitulo);
        tilDescripcion = findViewById(R.id.tilDescripcion);
        etTitulo = findViewById(R.id.etTitulo);
        etDescripcion = findViewById(R.id.etDescripcion);
        spDepartamento = findViewById(R.id.spDepartamento);
        tvErrorDepartamento = findViewById(R.id.tvErrorDepartamento);
        layoutEstado = findViewById(R.id.layoutEstado);
        spEstado = findViewById(R.id.spEstado);
        btnGuardar = findViewById(R.id.btnGuardar);

        ArrayAdapter<String> estadoAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Estados.ETIQUETAS);
        estadoAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEstado.setAdapter(estadoAdapter);
        layoutEstado.setVisibility(editando ? View.VISIBLE : View.GONE);

        departamentoAdapter = new ArrayAdapter<Departamento>(this,
                android.R.layout.simple_spinner_item, new ArrayList<Departamento>());
        departamentoAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDepartamento.setAdapter(departamentoAdapter);

        findViewById(R.id.btnReintentar).setOnClickListener(v -> iniciar());
        btnGuardar.setOnClickListener(v -> guardar());

        iniciar();
    }

    private void iniciar() {
        mostrarCargando();
        Call<?> pedido = repo.departamentos(false, new ResultCallback<List<Departamento>>() {
            @Override
            public void onSuccess(List<Departamento> lista) {
                departamentoAdapter.clear();
                departamentoAdapter.add(new Departamento(0, "Selecciona un departamento"));
                if (lista != null) departamentoAdapter.addAll(lista);
                if (editando) cargarIncidencia(); else mostrarFormulario();
            }

            @Override
            public void onError(ApiError e) {
                mostrarError(e.getMensaje());
            }
        });

        if (pedido != null) llamada = pedido;
    }

    private void cargarIncidencia() {
        llamada = repo.obtener(id, new ResultCallback<Incidencia>() {
            @Override
            public void onSuccess(Incidencia i) {
                etTitulo.setText(i.getTitulo());
                etDescripcion.setText(i.getDescripcion());
                spEstado.setSelection(Estados.indice(i.getEstado()));
                for (int p = 0; p < departamentoAdapter.getCount(); p++) {
                    Departamento d = departamentoAdapter.getItem(p);
                    if (d != null && d.getId() == i.getDepartamentoId()) {
                        spDepartamento.setSelection(p);
                        break;
                    }
                }
                mostrarFormulario();
            }

            @Override
            public void onError(ApiError e) {
                mostrarError(e.getMensaje());
            }
        });
    }

    private void guardar() {
        tilTitulo.setError(null);
        tilDescripcion.setError(null);
        tvErrorDepartamento.setVisibility(View.GONE);

        String titulo = textoDe(etTitulo);
        String descripcion = textoDe(etDescripcion);
        Departamento departamento = (Departamento) spDepartamento.getSelectedItem();

        boolean valido = true;
        if (titulo.isEmpty()) {
            tilTitulo.setError("El título es obligatorio.");
            valido = false;
        } else if (titulo.length() < TITULO_MIN || titulo.length() > TITULO_MAX) {
            tilTitulo.setError("El título debe tener entre " + TITULO_MIN + " y "
                    + TITULO_MAX + " caracteres.");
            valido = false;
        }
        if (descripcion.isEmpty()) {
            tilDescripcion.setError("La descripción es obligatoria.");
            valido = false;
        } else if (descripcion.length() < DESCRIPCION_MIN || descripcion.length() > DESCRIPCION_MAX) {
            tilDescripcion.setError("La descripción debe tener entre " + DESCRIPCION_MIN + " y "
                    + DESCRIPCION_MAX + " caracteres.");
            valido = false;
        }
        if (departamento == null || departamento.getId() == 0) {
            tvErrorDepartamento.setVisibility(View.VISIBLE);
            valido = false;
        }
        if (!valido) return;

        String estado = editando ? Estados.VALORES[spEstado.getSelectedItemPosition()] : null;
        IncidenciaRequest cuerpo = new IncidenciaRequest(titulo, descripcion,
                departamento.getId(), estado);

        enviando(true);
        ResultCallback<Void> callback = new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void ignorado) {
                Intent resultado = new Intent().putExtra(Extras.MENSAJE,
                        editando ? "Incidencia actualizada" : "Incidencia creada");
                setResult(RESULT_OK, resultado);
                finish();
            }

            @Override
            public void onError(ApiError e) {
                enviando(false);
                mostrarErrorDeGuardado(e);
            }
        };
        llamada = editando ? repo.actualizar(id, cuerpo, callback) : repo.crear(cuerpo, callback);
    }

    private void mostrarErrorDeGuardado(ApiError e) {
        if (e.getTipo() == ApiError.Tipo.CONFLICTO) {
            tilTitulo.setError("Ya existe una incidencia con este título en el departamento.");
        }
        AlertDialog.Builder dialogo = new AlertDialog.Builder(this)
                .setTitle(e.getTitulo())
                .setMessage(e.getMensaje());
        if (e.getTipo() == ApiError.Tipo.NO_ENCONTRADO) {
            // La incidencia se eliminó mientras se editaba: volvemos y la lista se refresca.
            setResult(RESULT_OK);
            dialogo.setCancelable(false).setPositiveButton("Aceptar", (d, w) -> finish());
        } else {
            dialogo.setPositiveButton("Aceptar", null);
            if (e.permiteReintento()) {
                dialogo.setNeutralButton("Reintentar", (d, w) -> guardar());
            }
        }
        dialogo.show();
    }

    private void enviando(boolean enviando) {
        btnGuardar.setEnabled(!enviando);
        btnGuardar.setText(enviando ? "Guardando..." : "Guardar");
        progress.setVisibility(enviando ? View.VISIBLE : View.GONE);
    }

    private void mostrarCargando() {
        progress.setVisibility(View.VISIBLE);
        contenido.setVisibility(View.GONE);
        error.setVisibility(View.GONE);
    }

    private void mostrarFormulario() {
        progress.setVisibility(View.GONE);
        error.setVisibility(View.GONE);
        contenido.setVisibility(View.VISIBLE);
    }

    private void mostrarError(String mensaje) {
        tvError.setText(mensaje);
        progress.setVisibility(View.GONE);
        contenido.setVisibility(View.GONE);
        error.setVisibility(View.VISIBLE);
    }

    private static String textoDe(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamada != null) llamada.cancel();
    }
}