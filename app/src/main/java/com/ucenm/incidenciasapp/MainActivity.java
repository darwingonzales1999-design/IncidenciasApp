package com.ucenm.incidenciasapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ucenm.incidenciasapp.model.Departamento;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.model.ResultadoPaginado;
import com.ucenm.incidenciasapp.repository.ApiError;
import com.ucenm.incidenciasapp.repository.IncidenciaRepository;
import com.ucenm.incidenciasapp.repository.ResultCallback;
import com.ucenm.incidenciasapp.ui.Estados;
import com.ucenm.incidenciasapp.ui.Extras;
import com.ucenm.incidenciasapp.ui.IncidenciaAdapter;
import com.ucenm.incidenciasapp.ui.SeleccionListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import retrofit2.Call;

public class MainActivity extends AppCompatActivity {

    private static final int TAM_PAGINA = 15;

    private enum Vista { CARGANDO, LISTA, VACIO, ERROR }

    private final IncidenciaRepository repo = IncidenciaRepository.getInstance();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private IncidenciaAdapter adapter;
    private ArrayAdapter<Departamento> departamentoAdapter;

    private RecyclerView recycler;
    private ProgressBar progress;
    private View vacio;
    private View error;
    private TextView tvVacio;
    private TextView tvError;
    private EditText etBuscar;
    private Spinner spDepartamento;
    private Spinner spEstado;

    private String busqueda = null;
    private String estadoFiltro = null;
    private Integer departamentoFiltro = null;

    private int pagina = 1;
    private boolean cargando = false;
    private boolean hayMas = true;
    private boolean departamentosCargados = false;

    private Call<?> llamadaLista;
    private Call<?> llamadaDepartamentos;

    private final Runnable aplicarBusqueda = () -> {
        busqueda = etBuscar.getText().toString().trim();
        cargarLista(true);
    };


    private final ActivityResultLauncher<Intent> lanzador = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK) {
                    Intent datos = resultado.getData();
                    if (datos != null && datos.hasExtra(Extras.MENSAJE)) {
                        Toast.makeText(this, datos.getStringExtra(Extras.MENSAJE),
                                Toast.LENGTH_SHORT).show();
                    }
                    cargarLista(true);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recycler = findViewById(R.id.recycler);
        progress = findViewById(R.id.progress);
        vacio = findViewById(R.id.vacio);
        error = findViewById(R.id.error);
        tvVacio = findViewById(R.id.tvVacio);
        tvError = findViewById(R.id.tvError);
        etBuscar = findViewById(R.id.etBuscar);
        spDepartamento = findViewById(R.id.spDepartamento);
        spEstado = findViewById(R.id.spEstado);

        configurarLista();
        configurarFiltros();

        findViewById(R.id.btnReintentar).setOnClickListener(v -> iniciar());
        findViewById(R.id.fabNuevo).setOnClickListener(v ->
                lanzador.launch(new Intent(this, FormularioActivity.class)));

        iniciar();
    }

    private void configurarLista() {
        adapter = new IncidenciaAdapter(incidencia -> {
            Intent intent = new Intent(this, DetalleActivity.class);
            intent.putExtra(Extras.ID, incidencia.getId());
            lanzador.launch(intent);
        });
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView rv, int dx, int dy) {
                if (dy <= 0 || cargando || !hayMas) return;
                LinearLayoutManager lm = (LinearLayoutManager) rv.getLayoutManager();
                if (lm != null && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) {
                    cargarLista(false);
                }
            }
        });
    }

    private void configurarFiltros() {
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacks(aplicarBusqueda);
                handler.postDelayed(aplicarBusqueda, 400);
            }
        });
        etBuscar.setOnEditorActionListener((v, actionId, event) -> {
            handler.removeCallbacks(aplicarBusqueda);
            aplicarBusqueda.run();
            return true;
        });


        List<String> estados = new ArrayList<>();
        estados.add("Todos los estados");
        for (String etiqueta : Estados.ETIQUETAS) estados.add(etiqueta);
        ArrayAdapter<String> estadoAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, estados);
        estadoAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEstado.setAdapter(estadoAdapter);
        spEstado.setOnItemSelectedListener(new SeleccionListener(pos -> {
            String nuevo = pos == 0 ? null : Estados.VALORES[pos - 1];
            if (!Objects.equals(nuevo, estadoFiltro)) {
                estadoFiltro = nuevo;
                cargarLista(true);
            }
        }));


        departamentoAdapter = new ArrayAdapter<Departamento>(this,
                android.R.layout.simple_spinner_item, new ArrayList<Departamento>());
        departamentoAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        departamentoAdapter.add(new Departamento(0, "Todos los departamentos"));
        spDepartamento.setAdapter(departamentoAdapter);
        spDepartamento.setOnItemSelectedListener(new SeleccionListener(pos -> {
            Departamento d = departamentoAdapter.getItem(pos);
            Integer nuevo = (d == null || d.getId() == 0) ? null : d.getId();
            if (!Objects.equals(nuevo, departamentoFiltro)) {
                departamentoFiltro = nuevo;
                cargarLista(true);
            }
        }));
    }


    private void iniciar() {
        mostrar(Vista.CARGANDO);
        if (departamentosCargados) {
            cargarLista(true);
            return;
        }
        llamadaDepartamentos = repo.departamentos(true, new ResultCallback<List<Departamento>>() {
            @Override
            public void onSuccess(List<Departamento> lista) {
                departamentosCargados = true;
                if (lista != null) departamentoAdapter.addAll(lista);
                cargarLista(true);
            }

            @Override
            public void onError(ApiError e) {
                tvError.setText(e.getMensaje());
                mostrar(Vista.ERROR);
            }
        });
    }

    private void cargarLista(boolean reiniciar) {
        if (llamadaLista != null) llamadaLista.cancel();
        if (reiniciar) {
            pagina = 1;
            hayMas = true;
            adapter.limpiar();
            mostrar(Vista.CARGANDO);
        }
        cargando = true;

        llamadaLista = repo.listar(busqueda, estadoFiltro, departamentoFiltro, pagina, TAM_PAGINA,
                new ResultCallback<ResultadoPaginado<Incidencia>>() {
                    @Override
                    public void onSuccess(ResultadoPaginado<Incidencia> r) {
                        cargando = false;
                        List<Incidencia> items = r != null ? r.getItems() : null;
                        if (items == null || items.isEmpty()) {
                            hayMas = false;
                        } else {
                            adapter.agregar(items);
                            hayMas = adapter.getItemCount() < r.getTotal();
                            pagina++;
                        }
                        if (adapter.getItemCount() == 0) {
                            tvVacio.setText(hayFiltros()
                                    ? "No se encontraron incidencias con esos filtros."
                                    : "Todavía no hay incidencias.\nToca + para crear la primera.");
                            mostrar(Vista.VACIO);
                        } else {
                            mostrar(Vista.LISTA);
                        }
                    }

                    @Override
                    public void onError(ApiError e) {
                        cargando = false;
                        if (adapter.getItemCount() > 0) {

                            Toast.makeText(MainActivity.this, e.getMensaje(),
                                    Toast.LENGTH_LONG).show();
                        } else {
                            tvError.setText(e.getMensaje());
                            mostrar(Vista.ERROR);
                        }
                    }
                });
    }

    private boolean hayFiltros() {
        return (busqueda != null && !busqueda.isEmpty())
                || estadoFiltro != null
                || departamentoFiltro != null;
    }

    private void mostrar(Vista vista) {
        progress.setVisibility(vista == Vista.CARGANDO ? View.VISIBLE : View.GONE);
        recycler.setVisibility(vista == Vista.LISTA ? View.VISIBLE : View.GONE);
        vacio.setVisibility(vista == Vista.VACIO ? View.VISIBLE : View.GONE);
        error.setVisibility(vista == Vista.ERROR ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(aplicarBusqueda);
        if (llamadaLista != null) llamadaLista.cancel();
        if (llamadaDepartamentos != null) llamadaDepartamentos.cancel();
    }
}