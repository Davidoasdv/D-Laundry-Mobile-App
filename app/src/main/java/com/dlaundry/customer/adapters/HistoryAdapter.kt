package com.dlaundry.customer.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.dlaundry.R
import com.dlaundry.models.Order
import com.dlaundry.utils.PriceCalculator

class HistoryAdapter(
    private val orders: List<Order>,
    private val onViewReceipt: (Order) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(orders[position])
        holder.btnViewReceipt.setOnClickListener { onViewReceipt(orders[position]) }
    }

    override fun getItemCount(): Int = orders.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvOrderId: TextView = itemView.findViewById(R.id.tvOrderId)
        private val tvServiceType: TextView = itemView.findViewById(R.id.tvServiceType)
        private val tvWeight: TextView = itemView.findViewById(R.id.tvWeight)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val cardStatus: CardView = itemView.findViewById(R.id.cardStatus)
        val btnViewReceipt: Button = itemView.findViewById(R.id.btnViewReceipt)

        fun bind(order: Order) {
            tvOrderId.text = order.id.take(8).uppercase()
            tvServiceType.text = order.serviceType
            tvWeight.text = "${order.estimatedWeight} kg"
            val displayPrice = if (order.actualPrice > 0) order.actualPrice else order.estimatedPrice
            tvPrice.text = PriceCalculator.formatRupiah(displayPrice)
            tvStatus.text = order.getStatusDisplay()
            tvDate.text = order.getFormattedDate()
            cardStatus.setCardBackgroundColor(order.getStatusColor())
        }
    }
}