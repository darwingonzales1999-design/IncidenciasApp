package com.ucenm.incidenciasapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.os.BundleCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.ucenm.incidenciasapp.api.MediaUrls;
import com.ucenm.incidenciasapp.model.Departamento;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.model.IncidenciaRequest;
import com.ucenm.incidenciasapp.repository.ApiError;
import com.ucenm.incidenciasapp.repository.IncidenciaRepository;
import com.ucenm.incidenciasapp.repository.ResultCallback;
import com.ucenm.incidenciasapp.ui.Archivos;
import com.ucenm.incidenciasapp.ui.Estados;
import com.ucenm.incidenciasapp.ui.Extras;
import com.ucenm.incidenciasapp.ui.Imagenes;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MultipartBody;
import retrofit2.Call;

public class FormularioActivity extends AppCompatActivity {

    private static final int TITULO_MIN = 5;
    private static final int TITULO_MAX = 150;
    private static final int DESCRIPCION_MIN = 10;
    private static final int DESCRIPCION_MAX = 1000;

    private static final String ESTADO_URI_PENDIENTE = "uriPendiente";

    private final IncidenciaRepository repo = IncidenciaRepository.getInstance();
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final ExecutorService segundoPlano = Executors.newSingleThreadExecutor();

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

    private View layoutMultimedia;
    private ImageView ivFoto;
    private TextView tvFotoEstado;
    private TextView tvVideoEstado;
    private Button btnQuitarFoto;
    private Button btnQuitarVideo;
    private View layoutSubida;
    private TextView tvSubida;
    private ProgressBar pbSubida;


    private Uri fotoNueva;
    private boolean quitarFoto;
    private boolean tieneFotoActual;
    private Uri videoNuevo;
    private boolean quitarVideo;
    private boolean tieneVideoActual;

    private Uri uriPendiente;
    private Runnable accionPendiente;

    private ArrayAdapter<Departamento> departamentoAdapter;
    private Call<?> llamada;

    private final ActivityResultLauncher<PickVisualMediaRequest> elegirFoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) ponerFotoNueva(uri);
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> elegirVideo =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) ponerVideoNuevo(uri);
            });

    private final ActivityResultLauncher<Uri> tomarFoto = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), tomada -> {
                if (Boolean.TRUE.equals(tomada) && uriPendiente != null) ponerFotoNueva(uriPendiente);
            });

    private final ActivityResultLauncher<Uri> grabarVideo = registerForActivityResult(
            new ActivityResultContracts.CaptureVideo(), grabado -> {
                if (Boolean.TRUE.equals(grabado) && uriPendiente != null) ponerVideoNuevo(uriPendiente);
            });

    private final ActivityResultLauncher<String> pedirPermisoCamara = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), concedido -> {
                Runnable accion = accionPendiente;
                accionPendiente = null;
                if (Boolean.TRUE.equals(concedido)) {
                    if (accion != null) accion.run();
                } else {
                    mostrarMensaje("Permiso de cámara denegado",
                            "Sin el permiso no se puede tomar la foto ni grabar el video. "
                                    + "Puedes elegir un archivo de la galería.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario);

        id = getIntent().getIntExtra(Extras.ID, -1);
        editando = id != -1;
        if (savedInstanceState != null) {
            uriPendiente = BundleCompat.getParcelable(
                    savedInstanceState, ESTADO_URI_PENDIENTE, Uri.class);
        }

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

        layoutMultimedia = findViewById(R.id.layoutMultimedia);
        ivFoto = findViewById(R.id.ivFoto);
        tvFotoEstado = findViewById(R.id.tvFotoEstado);
        tvVideoEstado = findViewById(R.id.tvVideoEstado);
        btnQuitarFoto = findViewById(R.id.btnQuitarFoto);
        btnQuitarVideo = findViewById(R.id.btnQuitarVideo);
        layoutSubida = findViewById(R.id.layoutSubida);
        tvSubida = findViewById(R.id.tvSubida);
        pbSubida = findViewById(R.id.pbSubida);
        layoutMultimedia.setVisibility(editando ? View.VISIBLE : View.GONE);
        if (editando) configurarMultimedia();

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
                cargarFotoActual();
                comprobarVideoActual();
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
                setResult(RESULT_OK, new Intent().putExtra(Extras.MENSAJE,
                        editando ? "Incidencia actualizada" : "Incidencia creada"));
                if (editando) {
                    procesarFoto();
                } else {
                    finish();
                }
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
        if (!enviando) layoutSubida.setVisibility(View.GONE);
        boolean habilitados = !enviando;
        for (int idBoton : new int[]{R.id.btnElegirFoto, R.id.btnTomarFoto, R.id.btnElegirVideo,
                R.id.btnGrabarVideo}) {
            findViewById(idBoton).setEnabled(habilitados);
        }
        btnQuitarFoto.setEnabled(habilitados);
        btnQuitarVideo.setEnabled(habilitados);
    }

    private void configurarMultimedia() {
        findViewById(R.id.btnElegirFoto).setOnClickListener(v -> elegirFoto.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        findViewById(R.id.btnElegirVideo).setOnClickListener(v -> elegirVideo.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                        .build()));

        // El permiso de cámara se pide solo en el momento de usarla.
        findViewById(R.id.btnTomarFoto).setOnClickListener(v -> conPermisoDeCamara(() -> {
            try {
                uriPendiente = crearUriTemporal("foto_", ".jpg");
                tomarFoto.launch(uriPendiente);
            } catch (IOException e) {
                Toast.makeText(this, "No se pudo preparar la cámara.", Toast.LENGTH_LONG).show();
            }
        }));
        findViewById(R.id.btnGrabarVideo).setOnClickListener(v -> conPermisoDeCamara(() -> {
            try {
                uriPendiente = crearUriTemporal("video_", ".mp4");
                grabarVideo.launch(uriPendiente);
            } catch (IOException e) {
                Toast.makeText(this, "No se pudo preparar la cámara.", Toast.LENGTH_LONG).show();
            }
        }));

        btnQuitarFoto.setOnClickListener(v -> {
            if (fotoNueva != null) {
                fotoNueva = null;
            } else {
                quitarFoto = !quitarFoto;
            }
            mostrarFoto();
        });
        btnQuitarVideo.setOnClickListener(v -> {
            if (videoNuevo != null) {
                videoNuevo = null;
            } else {
                quitarVideo = !quitarVideo;
            }
            actualizarTextosVideo();
        });
    }

    private void conPermisoDeCamara(Runnable accion) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            accion.run();
        } else {
            accionPendiente = accion;
            pedirPermisoCamara.launch(Manifest.permission.CAMERA);
        }
    }

    private Uri crearUriTemporal(String prefijo, String sufijo) throws IOException {
        File carpeta = new File(getCacheDir(), "media");
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta temporal");
        }
        File archivo = File.createTempFile(prefijo, sufijo, carpeta);
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archivo);
    }

    private void ponerFotoNueva(Uri uri) {
        fotoNueva = uri;
        quitarFoto = false;
        mostrarFoto();
    }

    private void ponerVideoNuevo(Uri uri) {
        videoNuevo = uri;
        quitarVideo = false;
        actualizarTextosVideo();
    }

    private void cargarFotoActual() {
        tieneFotoActual = false;
        Glide.with(this)
                .load(MediaUrls.imagen(id))
                .signature(MediaUrls.firma())
                .placeholder(R.drawable.ic_image_placeholder)
                .error(R.drawable.ic_image_placeholder)
                .centerCrop()
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                                @NonNull Target<Drawable> target, boolean isFirstResource) {
                        tieneFotoActual = false;
                        actualizarTextosFoto();
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(@NonNull Drawable resource,
                                                   @NonNull Object model, Target<Drawable> target,
                                                   @NonNull DataSource dataSource, boolean isFirstResource) {
                        tieneFotoActual = true;
                        actualizarTextosFoto();
                        return false;
                    }
                })
                .into(ivFoto);
    }


    private void mostrarFoto() {
        if (fotoNueva != null) {
            Glide.with(this).load(fotoNueva).centerCrop().into(ivFoto);
        } else if (quitarFoto) {
            Glide.with(this).clear(ivFoto);
            ivFoto.setImageResource(R.drawable.ic_image_placeholder);
        } else {
            cargarFotoActual();
            return;
        }
        actualizarTextosFoto();
    }

    private void actualizarTextosFoto() {
        if (fotoNueva != null) {
            tvFotoEstado.setText("Foto nueva: se enviará al guardar.");
            btnQuitarFoto.setText("Descartar foto nueva");
            btnQuitarFoto.setVisibility(View.VISIBLE);
        } else if (quitarFoto) {
            tvFotoEstado.setText("La foto se quitará al guardar.");
            btnQuitarFoto.setText("Deshacer");
            btnQuitarFoto.setVisibility(View.VISIBLE);
        } else if (tieneFotoActual) {
            tvFotoEstado.setText("");
            btnQuitarFoto.setText("Quitar foto");
            btnQuitarFoto.setVisibility(View.VISIBLE);
        } else {
            tvFotoEstado.setText("Sin foto.");
            btnQuitarFoto.setVisibility(View.GONE);
        }
    }

    private void comprobarVideoActual() {
        repo.comprobarVideo(id, new ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean hayVideo) {
                tieneVideoActual = Boolean.TRUE.equals(hayVideo);
                actualizarTextosVideo();
            }

            @Override
            public void onError(ApiError e) {
                tvVideoEstado.setText("No se pudo comprobar el video: " + e.getMensaje());
            }
        });
    }

    private void actualizarTextosVideo() {
        if (videoNuevo != null) {
            String nombre = Archivos.nombre(getContentResolver(), videoNuevo);
            long bytes = Archivos.tamano(getContentResolver(), videoNuevo);
            tvVideoEstado.setText("Video nuevo: " + nombre
                    + (bytes > 0 ? " (" + String.format(Locale.US, "%.1f MB", bytes / 1048576.0) + ")" : "")
                    + ". Se enviará al guardar.");
            btnQuitarVideo.setText("Descartar video nuevo");
            btnQuitarVideo.setVisibility(View.VISIBLE);
        } else if (quitarVideo) {
            tvVideoEstado.setText("El video se quitará al guardar.");
            btnQuitarVideo.setText("Deshacer");
            btnQuitarVideo.setVisibility(View.VISIBLE);
        } else if (tieneVideoActual) {
            tvVideoEstado.setText("Esta incidencia tiene un video.");
            btnQuitarVideo.setText("Quitar video");
            btnQuitarVideo.setVisibility(View.VISIBLE);
        } else {
            tvVideoEstado.setText("Sin video.");
            btnQuitarVideo.setVisibility(View.GONE);
        }
    }

    private void mostrarSubida(String texto) {
        layoutSubida.setVisibility(View.VISIBLE);
        tvSubida.setText(texto);
        pbSubida.setIndeterminate(true);
    }

    private void actualizarProgreso(String texto, int porcentaje) {
        tvSubida.setText(texto);
        pbSubida.setIndeterminate(false);
        pbSubida.setProgress(porcentaje);
    }

    private void procesarFoto() {
        if (quitarFoto) {
            mostrarSubida("Quitando la foto...");
            llamada = repo.eliminarImagen(id, alTerminarPaso(true, () -> {
                quitarFoto = false;
                tieneFotoActual = false;
            }));
        } else if (fotoNueva != null) {
            final Uri uri = fotoNueva;
            mostrarSubida("Preparando la foto...");
            segundoPlano.execute(() -> {
                final String base64;
                try {
                    byte[] jpeg = Imagenes.prepararJpeg(getContentResolver(), uri);
                    base64 = Base64.encodeToString(jpeg, Base64.NO_WRAP);
                } catch (Exception e) {
                    principal.post(() -> {
                        if (isDestroyed()) return;
                        enviando(false);
                        mostrarMensaje("No se pudo leer la foto",
                                "Los datos de la incidencia ya se guardaron. "
                                        + "Elige otra foto e intenta guardar de nuevo.");
                    });
                    return;
                }
                principal.post(() -> {
                    if (!isDestroyed()) enviarFoto(base64);
                });
            });
        } else {
            procesarVideo();
        }
    }

    private void enviarFoto(final String base64) {
        mostrarSubida("Subiendo la foto...");
        String nombre = "foto_" + System.currentTimeMillis() + ".jpg";
        llamada = repo.subirImagenBase64(id, nombre, base64, alTerminarPaso(false, () -> {
            fotoNueva = null;
            tieneFotoActual = true;
        }));
    }

    private void procesarVideo() {
        if (quitarVideo) {
            mostrarSubida("Quitando el video...");
            llamada = repo.eliminarVideo(id, alTerminarPaso(true, () -> {
                quitarVideo = false;
                tieneVideoActual = false;
            }));
        } else if (videoNuevo != null) {
            mostrarSubida("Subiendo el video...");
            MultipartBody.Part parte = Archivos.parteDeVideo(getContentResolver(), videoNuevo,
                    porcentaje -> principal.post(() -> {
                        if (!isDestroyed()) actualizarProgreso(
                                "Subiendo el video... " + porcentaje + "%", porcentaje);
                    }));
            llamada = repo.subirVideo(id, parte, alTerminarPaso(false, () -> {
                videoNuevo = null;
                tieneVideoActual = true;
            }));
        } else {
            terminar();
        }
    }

    private ResultCallback<Void> alTerminarPaso(final boolean esQuitar, final Runnable alExito) {
        return new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void ignorado) {
                MediaUrls.invalidar();
                alExito.run();
                continuar();
            }

            @Override
            public void onError(ApiError e) {
                if (esQuitar && e.getTipo() == ApiError.Tipo.NO_ENCONTRADO) {
                    MediaUrls.invalidar();
                    alExito.run();
                    continuar();
                    return;
                }
                enviando(false);
                mostrarErrorDePaso(e);
            }
        };
    }

    private void continuar() {
        if (quitarFoto || fotoNueva != null) procesarFoto(); else procesarVideo();
    }

    private void terminar() {
        MediaUrls.invalidar();
        setResult(RESULT_OK, new Intent().putExtra(Extras.MENSAJE, "Incidencia actualizada"));
        finish();
    }

    private void mostrarErrorDePaso(ApiError e) {
        AlertDialog.Builder dialogo = new AlertDialog.Builder(this)
                .setTitle(e.getTitulo())
                .setMessage(e.getMensaje() + "\n\nLos datos de la incidencia ya se guardaron. "
                        + "La foto o el video siguen en espera.");
        if (e.getTipo() == ApiError.Tipo.NO_ENCONTRADO) {
            dialogo.setCancelable(false).setPositiveButton("Aceptar", (d, w) -> finish());
        } else {
            dialogo.setPositiveButton("Aceptar", null);
            if (e.permiteReintento()) {
                dialogo.setNeutralButton("Reintentar", (d, w) -> {
                    enviando(true);
                    continuar();
                });
            }
        }
        dialogo.show();
    }

    private void mostrarMensaje(String titulo, String mensaje) {
        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setPositiveButton("Aceptar", null)
                .show();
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
    protected void onSaveInstanceState(@NonNull Bundle salida) {
        super.onSaveInstanceState(salida);
        salida.putParcelable(ESTADO_URI_PENDIENTE, uriPendiente);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamada != null) llamada.cancel();
        segundoPlano.shutdownNow();
    }
}