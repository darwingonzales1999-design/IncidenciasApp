package com.ucenm.incidenciasapp.ui;

import android.view.View;
import android.widget.AdapterView;

public class SeleccionListener implements AdapterView.OnItemSelectedListener {

    public interface Accion {
        void alSeleccionar(int posicion);
    }

    private final Accion accion;

    public SeleccionListener(Accion accion) {
        this.accion = accion;
    }

    @Override
    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
        accion.alSeleccionar(position);
    }

    @Override
    public void onNothingSelected(AdapterView<?> parent) {
        // Nada que hacer.
    }
}