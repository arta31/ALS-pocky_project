package com.example.als_pocky.kebun7

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.als_pocky.data7.model.KebunModel
import com.example.als_pocky.databinding.ItemKebunBinding

// Adapter RecyclerView untuk daftar kebun (pola sama dengan PhotoAdapter di modul)
// 💡 BARU: onEdit & onHapus adalah fungsi (lambda) yang dikirim dari KebunActivity,
// jadi adapter cukup "melapor" item mana yang diklik
class KebunAdapter(
    private val items: List<KebunModel>,
    private val onEdit: (KebunModel) -> Unit,
    private val onHapus: (KebunModel) -> Unit,
    private val onQr: (KebunModel) -> Unit       // Progres 8 (P14): tombol QR kebun
) : RecyclerView.Adapter<KebunAdapter.KebunViewHolder>() {

    inner class KebunViewHolder(val binding: ItemKebunBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): KebunViewHolder {
        val binding = ItemKebunBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return KebunViewHolder(binding)
    }

    override fun onBindViewHolder(holder: KebunViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvNamaKebun.text = item.nama_kebun
        holder.binding.tvLokasi.text = item.lokasi
        holder.binding.tvDetail.text = "${item.luas_ha} ha · ${item.jumlah_pohon} pohon"

        holder.binding.btnEdit.setOnClickListener { onEdit(item) }
        holder.binding.btnHapus.setOnClickListener { onHapus(item) }
        holder.binding.btnQr.setOnClickListener { onQr(item) }
        // Klik kartu juga membuka form edit
        holder.binding.root.setOnClickListener { onEdit(item) }
    }

    override fun getItemCount(): Int = items.size
}
