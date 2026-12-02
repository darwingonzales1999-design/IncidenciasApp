package com.ucenm.incidenciasapp;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.slider.Slider;
import com.ucenm.incidenciasapp.api.MediaUrls;
import com.ucenm.incidenciasapp.model.Incidencia;
import com.ucenm.incidenciasapp.repository.ApiError;
import com.ucenm.incidenciasapp.repository.IncidenciaRepository;
import com.ucenm.incidenciasapp.repository.ResultCallback;
import com.ucenm.incidenciasapp.ui.Estados;
import com.ucenm.incidenciasapp.ui.Extras;
import com.ucenm.incidenciasapp.ui.Formato;

import java.util.Locale;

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

    private ImageView ivFoto;
    private TextView tvFotoEstado;
    private PlayerView playerView;
    private TextView tvVideoEstado;
    private ExoPlayer reproductor;

    private Button btnLeer;
    private TextView tvVelocidad;
    private Slider sliderVelocidad;
    private TextToSpeech voz;
    private boolean vozLista = false;
    private boolean leyendo = false;
    private int numeroLectura = 0;

    private Call<?> llamada;
    private Call<?> llamadaVideo;

    private final ActivityResultLauncher<Intent> lanzadorEditar = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK) {
                    Intent datos = resultado.getData();
                    if (datos != null && datos.hasExtra(Extras.MENSAJE)) {
                        Toast.makeText(this, datos.getStringExtra(Extras.MENSAJE),
                                Toast.LENGTH_SHORT).show();
                    }
                    setResult(RESULT_OK); // la lista debe refrescarse al volver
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

        ivFoto = findViewById(R.id.ivFoto);
        tvFotoEstado = findViewById(R.id.tvFotoEstado);
        playerView = findViewById(R.id.playerView);
        tvVideoEstado = findViewById(R.id.tvVideoEstado);
        btnLeer = findViewById(R.id.btnLeer);
        tvVelocidad = findViewById(R.id.tvVelocidad);
        sliderVelocidad = findViewById(R.id.sliderVelocidad);

        btnReintentar.setOnClickListener(v -> {
            if (modoVolver) finish(); else cargar();
        });
        btnEditar.setOnClickListener(v -> {
            Intent intent = new Intent(this, FormularioActivity.class);
            intent.putExtra(Extras.ID, id);
            lanzadorEditar.launch(intent);
        });
        btnEliminar.setOnClickListener(v -> confirmarEliminacion());

        configurarVoz();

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
                cargarFoto();
                comprobarVideo();
            }

            @Override
            public void onError(ApiError e) {
                tvError.setText(e.getMensaje());
                modoVolver = e.getTipo() == ApiError.Tipo.NO_ENCONTRADO;
                btnReintentar.setText(modoVolver ? "Volver" : "Reintentar");
                if (modoVolver) setResult(RESULT_OK); // el registro ya no existe: refrescar lista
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

    private void habilitarAcciones(boolean habilitadas) {
        btnEditar.setEnabled(habilitadas);
        btnEliminar.setEnabled(habilitadas);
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
        habilitarAcciones(false);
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
                habilitarAcciones(true);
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

    private void cargarFoto() {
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
                        tvFotoEstado.setText("Sin foto. Puedes agregarla desde Editar.");
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(@NonNull Drawable resource,
                                                   @NonNull Object model, Target<Drawable> target,
                                                   @NonNull DataSource dataSource, boolean isFirstResource) {
                        tvFotoEstado.setText("");
                        return false;
                    }
                })
                .into(ivFoto);
    }

    private void comprobarVideo() {
        if (llamadaVideo != null) llamadaVideo.cancel();
        llamadaVideo = repo.comprobarVideo(id, new ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean hayVideo) {
                if (Boolean.TRUE.equals(hayVideo)) {
                    mostrarVideo();
                } else {
                    liberarReproductor();
                    playerView.setVisibility(View.GONE);
                    tvVideoEstado.setText("Sin video. Puedes agregarlo desde Editar.");
                }
            }

            @Override
            public void onError(ApiError e) {
                tvVideoEstado.setText("No se pudo comprobar el video: " + e.getMensaje());
            }
        });
    }

    private void mostrarVideo() {
        liberarReproductor();
        reproductor = new ExoPlayer.Builder(this).build();
        reproductor.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException e) {
                Toast.makeText(DetalleActivity.this,
                        "No se pudo reproducir el video.", Toast.LENGTH_LONG).show();
            }
        });
        playerView.setPlayer(reproductor);
        reproductor.setMediaItem(MediaItem.fromUri(MediaUrls.video(id)));
        reproductor.prepare();
        playerView.setVisibility(View.VISIBLE);
        tvVideoEstado.setText("");
    }

    private void liberarReproductor() {
        if (reproductor != null) {
            playerView.setPlayer(null);
            reproductor.release();
            reproductor = null;
        }
    }

    private void mostrarMensaje(String titulo, String mensaje) {
        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setPositiveButton("Aceptar", null)
                .show();
    }

    private void configurarVoz() {
        voz = new TextToSpeech(this, this::alIniciarVoz);

        btnLeer.setOnClickListener(v -> alternarLectura());
        sliderVelocidad.addOnChangeListener((slider, valor, delUsuario) ->
                tvVelocidad.setText(String.format(Locale.US, "Velocidad: %.2fx", valor)));
        sliderVelocidad.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) { }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                if (leyendo) leer(); // vuelve a leer con la velocidad nueva
            }
        });
    }

    private void alIniciarVoz(int estado) {
        if (estado != TextToSpeech.SUCCESS) return;

        String[] idiomas = {"es-HN", "es-MX", "es-US", "es-ES", "es"};
        for (String etiqueta : idiomas) {
            int resultado = voz.setLanguage(Locale.forLanguageTag(etiqueta));
            if (resultado >= TextToSpeech.LANG_AVAILABLE) {
                vozLista = true;
                break;
            }
        }

        voz.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) { }

            @Override
            public void onDone(String utteranceId) {
                terminoLectura(utteranceId);
            }

            @Override
            public void onError(String utteranceId) {
                terminoLectura(utteranceId);
            }

            @Override
            public void onStop(String utteranceId, boolean interrumpida) {
                terminoLectura(utteranceId);
            }
        });
    }

    private void terminoLectura(String utteranceId) {
        runOnUiThread(() -> {
            if (("lectura-" + numeroLectura).equals(utteranceId)) {
                leyendo = false;
                btnLeer.setText("Leer en voz alta");
            }
        });
    }

    private void alternarLectura() {
        if (!vozLista) {
            mostrarMensaje("Voz en español no disponible",
                    "Este teléfono no tiene una voz en español instalada. "
                            + "Instálala en Ajustes → Idioma → Salida de texto a voz.");
            return;
        }
        if (leyendo) {
            leyendo = false;
            btnLeer.setText("Leer en voz alta");
            voz.stop();
        } else {
            leer();
        }
    }

    private void leer() {
        if (actual == null) return;
        String texto = "Incidencia: " + actual.getTitulo()
                + ". Estado: " + Estados.etiqueta(actual.getEstado())
                + ". Departamento: " + (actual.getDepartamentoNombre() != null
                ? actual.getDepartamentoNombre() : actual.getDepartamentoId())
                + ". Descripción: " + actual.getDescripcion();

        voz.setSpeechRate(sliderVelocidad.getValue());
        numeroLectura++;
        leyendo = true;
        btnLeer.setText("Detener lectura");
        voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "lectura-" + numeroLectura);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reproductor != null) reproductor.pause();
        if (voz != null && leyendo) {
            leyendo = false;
            btnLeer.setText("Leer en voz alta");
            voz.stop();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamada != null) llamada.cancel();
        if (llamadaVideo != null) llamadaVideo.cancel();
        liberarReproductor();
        if (voz != null) {
            voz.stop();
            voz.shutdown();
        }
    }
}