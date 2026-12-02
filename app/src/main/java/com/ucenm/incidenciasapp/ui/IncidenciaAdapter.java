package com.ucenm.incidenciasapp.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.ucenm.incidenciasapp.R;
import com.ucenm.incidenciasapp.api.MediaUrls;
import com.ucenm.incidenciasapp.model.Incidencia;

import java.util.ArrayList;
import java.util.List;

public class IncidenciaAdapter extends RecyclerView.Adapter<IncidenciaAdapter.VH> {

    public interface OnItemClick {
        void alTocar(Incidencia incidencia);
    }

    private final List<Incidencia> datos = new ArrayList<>();
    private final OnItemClick listener;

    public IncidenciaAdapter(OnItemClick listener) {
        this.listener = listener;
    }

    public void limpiar() {
        int cantidad = datos.size();
        datos.clear();
        notifyItemRangeRemoved(0, cantidad);
    }

    public void agregar(List<Incidencia> nuevas) {
        int inicio = datos.size();
        datos.addAll(nuevas);
        notifyItemRangeInserted(inicio, nuevas.size());
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_incidencia, parent, false);
        return new VH(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        final Incidencia i = datos.get(position);
        holder.tvTitulo.setText(i.getTitulo());
        holder.tvDepartamento.setText(i.getDepartamentoNombre() != null
                ? i.getDepartamentoNombre()
                : "Departamento " + i.getDepartamentoId());
        holder.tvEstado.setText(Estados.etiqueta(i.getEstado()));
        holder.tvEstado.setTextColor(Estados.color(i.getEstado()));
        holder.tvFecha.setText(Formato.fecha(i.getFechaReporte()));
        Glide.with(holder.itemView)
                .load(MediaUrls.imagen(i.getId()))
                .signature(MediaUrls.firma())
                .placeholder(R.drawable.ic_image_placeholder)
                .error(R.drawable.ic_image_placeholder)
                .centerCrop()
                .into(holder.ivMiniatura);
        holder.itemView.setOnClickListener(v -> listener.alTocar(i));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivMiniatura;
        final TextView tvTitulo;
        final TextView tvDepartamento;
        final TextView tvEstado;
        final TextView tvFecha;

        VH(@NonNull View itemView) {
            super(itemView);
            ivMiniatura = itemView.findViewById(R.id.ivMiniatura);
            tvTitulo = itemView.findViewById(R.id.tvTitulo);
            tvDepartamento = itemView.findViewById(R.id.tvDepartamento);
            tvEstado = itemView.findViewById(R.id.tvEstado);
            tvFecha = itemView.findViewById(R.id.tvFecha);
        }
    }
}