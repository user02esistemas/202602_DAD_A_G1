package com.example.dad_movilbus.ui;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dad_movilbus.R;
import com.example.dad_movilbus.databinding.ItemModuloBinding;

import java.util.List;

/** Muestra los módulos del panel administrativo como tarjetas con icono. */
public class ModuloAdapter extends RecyclerView.Adapter<ModuloAdapter.Titular> {

    public interface AlTocar {
        void alTocar(Modulo modulo);
    }

    private final List<Modulo> modulos;
    private final AlTocar alTocar;

    public ModuloAdapter(List<Modulo> modulos, AlTocar alTocar) {
        this.modulos = modulos;
        this.alTocar = alTocar;
    }

    @NonNull
    @Override
    public Titular onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        ItemModuloBinding binding = ItemModuloBinding.inflate(
                LayoutInflater.from(padre.getContext()), padre, false);
        return new Titular(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Titular titular, int posicion) {
        final Modulo modulo = modulos.get(posicion);
        int color = ContextCompat.getColor(titular.itemView.getContext(), modulo.color);

        titular.binding.textoTitulo.setText(modulo.titulo);
        titular.binding.textoDescripcion.setText(modulo.descripcion);
        titular.binding.icono.setImageResource(modulo.icono);
        titular.binding.icono.setImageTintList(ColorStateList.valueOf(color));
        ViewCompat.setBackgroundTintList(titular.binding.icono,
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 28)));
        titular.binding.iconoChevron.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(titular.itemView.getContext(), R.color.texto_secundario)));

        titular.itemView.setOnClickListener(v -> alTocar.alTocar(modulo));
    }

    @Override
    public int getItemCount() {
        return modulos.size();
    }

    static class Titular extends RecyclerView.ViewHolder {
        final ItemModuloBinding binding;

        Titular(ItemModuloBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
