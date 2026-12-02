package com.dlaundry.customer.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.dlaundry.R
import com.dlaundry.models.Service
import com.dlaundry.utils.PriceCalculator

class ServiceAdapter(
    private var services: List<Service>,
    private var selectedPosition: Int = 0,
    private val onServiceSelected: (Service, Int) -> Unit
) : RecyclerView.Adapter<ServiceAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_service_option, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val service = services[position]
        holder.bind(service, position == selectedPosition)

        holder.itemView.setOnClickListener {
            val oldPosition = selectedPosition
            selectedPosition = position
            notifyItemChanged(oldPosition)
            notifyItemChanged(selectedPosition)
            onServiceSelected(service, position)
        }
    }

    override fun getItemCount(): Int = services.size

    fun updateServices(newServices: List<Service>) {
        services = newServices
        selectedPosition = 0
        notifyDataSetChanged()
    }

    fun getSelectedService(): Service? {
        return if (services.isNotEmpty() && selectedPosition < services.size) {
            services[selectedPosition]
        } else null
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardService: CardView = itemView.findViewById(R.id.cardService)
        private val tvServiceName: TextView = itemView.findViewById(R.id.tvServiceName)
        private val tvPricePerKg: TextView = itemView.findViewById(R.id.tvPricePerKg)
        private val tvEstimateTime: TextView = itemView.findViewById(R.id.tvEstimateTime)
        private val rbSelected: RadioButton = itemView.findViewById(R.id.rbSelected)

        fun bind(service: Service, isSelected: Boolean) {
            tvServiceName.text = service.name
            tvPricePerKg.text = PriceCalculator.formatRupiah(service.pricePerKg) + "/kg"
            tvEstimateTime.text = "${service.estimatedTime} hari"
            rbSelected.isChecked = isSelected

            if (isSelected) {
                cardService.setCardBackgroundColor(0xFFE3F2FD.toInt())
            } else {
                cardService.setCardBackgroundColor(0xFFFFFFFF.toInt())
            }
        }
    }
}