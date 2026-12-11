package com.btelly.ui.adapter

import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.btelly.R
import com.btelly.feature.marmot.domain.MarmotModels.Live

class GroupAdapter(
    private val onGroupClick: (Int, Live) -> Unit
) : ListAdapter<Live, GroupAdapter.VH>(DIFF) {

    var currentSelected: Int = 0
        set(value) {
            if (field == value) return
            val old = field
            field = value
            if (old in 0 until itemCount) notifyItemChanged(old, PAYLOAD_SELECTION)
            if (value in 0 until itemCount) notifyItemChanged(value, PAYLOAD_SELECTION)
        }

    var channelRecyclerView: RecyclerView? = null

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.group_name)
        val count: TextView = itemView.findViewById(R.id.group_count)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_marmot_group, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains(PAYLOAD_SELECTION)) {
            holder.itemView.isSelected = (position == currentSelected)
            return
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.name.text = item.name
        holder.count.text = item.vods.size.toString()
        holder.itemView.isSelected = (position == currentSelected)

        holder.itemView.setOnFocusChangeListener { _, hasFocus ->
            val pos = holder.bindingAdapterPosition
            if (hasFocus && pos != RecyclerView.NO_POSITION) {
                currentSelected = pos
                // 电视端旗舰体验：聚焦分组即实时联动预览右侧频道列表
                onGroupClick(pos, getItem(pos))
            }
        }

        holder.itemView.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) onGroupClick(pos, getItem(pos))
        }

        holder.itemView.setOnKeyListener { _, keyCode, event ->
            val pos = holder.bindingAdapterPosition
            if (event.action != KeyEvent.ACTION_DOWN || pos == RecyclerView.NO_POSITION) {
                return@setOnKeyListener false
            }
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    onGroupClick(pos, getItem(pos))
                    channelRecyclerView?.post {
                        channelRecyclerView?.scrollToPosition(0)
                        channelRecyclerView?.post {
                            channelRecyclerView?.layoutManager?.findViewByPosition(0)?.requestFocus()
                        }
                    }
                    return@setOnKeyListener true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> return@setOnKeyListener true
            }
            false
        }
    }

    companion object {
        private const val PAYLOAD_SELECTION = "selection"
        private val DIFF = object : DiffUtil.ItemCallback<Live>() {
            override fun areItemsTheSame(o: Live, n: Live) = o.tag == n.tag
            override fun areContentsTheSame(o: Live, n: Live) =
                o.name == n.name && o.tag == n.tag && o.vods.size == n.vods.size
        }
    }
}
