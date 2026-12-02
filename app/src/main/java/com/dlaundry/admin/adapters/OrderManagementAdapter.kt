package com.dlaundry.admin.adapters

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

class OrderManagementAdapter(
    private var orders: List<Order>,
    private val onAction: (action: String, order: Order) -> Unit
) : RecyclerView.Adapter<OrderManagementAdapter.ViewHolder>() {

    fun updateList(newOrders: List<Order>) {
        orders = newOrders
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order_management, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(orders[position])
    }

    override fun getItemCount(): Int = orders.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvOrderId: TextView = itemView.findViewById(R.id.tvOrderId)
        private val tvCustomerName: TextView = itemView.findViewById(R.id.tvCustomerName)
        private val tvServiceType: TextView = itemView.findViewById(R.id.tvServiceType)
        private val tvWeight: TextView = itemView.findViewById(R.id.tvWeight)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val cardStatus: CardView = itemView.findViewById(R.id.cardStatus)
        private val btnConfirm: Button = itemView.findViewById(R.id.btnConfirm)
        private val btnReject: Button = itemView.findViewById(R.id.btnReject)
        private val btnUpdateStatus: Button = itemView.findViewById(R.id.btnUpdateStatus)
        private val btnInputWeight: Button = itemView.findViewById(R.id.btnInputWeight)
        private val btnPrint: Button = itemView.findViewById(R.id.btnPrint)
        private val btnDelete: Button = itemView.findViewById(R.id.btnDelete)
        private val btnPrintPacking: Button = itemView.findViewById(R.id.btnPrintPacking)

        fun bind(order: Order) {
            tvOrderId.text = order.id.take(8).uppercase()
            tvCustomerName.text = order.customerName
            tvServiceType.text = order.serviceType
            tvWeight.text = if (order.actualWeight > 0) "${order.actualWeight} kg" else "${order.estimatedWeight} kg (est.)"
            tvPrice.text = if (order.actualPrice > 0) PriceCalculator.formatRupiah(order.actualPrice)
            else PriceCalculator.formatRupiah(order.estimatedPrice)
            tvStatus.text = order.getStatusDisplay()
            tvDate.text = order.getFormattedDate()
            cardStatus.setCardBackgroundColor(order.getStatusColor())

            btnConfirm.visibility = if (order.status == "menunggu_konfirmasi") View.VISIBLE else View.GONE
            btnReject.visibility = if (order.status == "menunggu_konfirmasi") View.VISIBLE else View.GONE
            btnUpdateStatus.visibility = if (order.status in listOf("antri", "cuci", "setrika")) View.VISIBLE else View.GONE
            btnInputWeight.visibility = if (order.status in listOf("antri", "cuci", "setrika") && order.actualWeight == 0.0) View.VISIBLE else View.GONE

            // Tombol Cetak SELALU tampil
            btnPrint.visibility = View.VISIBLE
            btnDelete.visibility = View.VISIBLE
            btnPrintPacking.visibility = View.VISIBLE

            btnConfirm.setOnClickListener { onAction("confirm", order) }
            btnReject.setOnClickListener { onAction("reject", order) }
            btnUpdateStatus.setOnClickListener { onAction("update_status", order) }
            btnInputWeight.setOnClickListener { onAction("input_weight", order) }
            btnPrint.setOnClickListener { onAction("print", order) }
            btnDelete.setOnClickListener { onAction("delete", order) }
            btnPrintPacking.setOnClickListener { onAction("print_packing", order) }
        }
    }
}