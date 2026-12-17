package com.example.dad_movilbus.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dad_movilbus.databinding.ItemFilaBinding;

import java.util.ArrayList;
import java.util.List;

/** Adaptador compartido por las listas de buses, conductores, ciudades, rutas y viajes. */
public class FilaAdapter extends RecyclerView.Adapter<FilaAdapter.Titular> {

    public interface AlTocar {
        void alTocar(Fila fila);
    }

    private final List<Fila> filas = new ArrayList<>();
    private final AlTocar alTocar;

    public FilaAdapter(AlTocar alTocar) {
        this.alTocar = alTocar;
    }

    public void setFilas(List<Fila> nuevas) {
        filas.clear();
        filas.addAll(nuevas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Titular onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        ItemFilaBinding binding = ItemFilaBinding.inflate(
                LayoutInflater.from(padre.getContext()), padre, false);
        return new Titular(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Titular titular, int posicion) {
        final Fila fila = filas.get(posicion);
        titular.binding.textoTitulo.setText(fila.titulo);

        if (fila.subtitulo == null || fila.subtitulo.isEmpty()) {
            titular.binding.textoSubtitulo.setVisibility(View.GONE);
        } else {
            titular.binding.textoSubtitulo.setVisibility(View.VISIBLE);
            titular.binding.textoSubtitulo.setText(fila.subtitulo);
        }

        UiUtils.aplicarEtiqueta(titular.binding.textoEtiqueta, fila.etiqueta);
        titular.itemView.setOnClickListener(v -> alTocar.alTocar(fila));
    }

    @Override
    public int getItemCount() {
        return filas.size();
    }

    static class Titular extends RecyclerView.ViewHolder {
        final ItemFilaBinding binding;

        Titular(ItemFilaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
