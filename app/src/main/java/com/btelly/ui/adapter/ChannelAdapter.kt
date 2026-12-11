package com.btelly.ui.adapter

import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.btelly.R
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import com.btelly.feature.marmot.epg.EpgRepository

class ChannelAdapter(
    private val onChannelClick: (Vod) -> Unit,
    private val onFavoriteToggle: ((Vod) -> Unit)? = null
) : ListAdapter<Vod, ChannelAdapter.VH>(DIFF) {

    var currentPlayingUrl: String? = null
        set(value) {
            if (field == value) return
            field = value
            if (itemCount > 0) notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE)
        }

    var groupRecyclerView: RecyclerView? = null
    var groupAdapter: GroupAdapter? = null

    fun refreshEpgBadges() {
        if (itemCount > 0) notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE)
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val indexText: TextView = itemView.findViewById(R.id.channel_index)
        val name: TextView = itemView.findViewById(R.id.channel_name)
        val epgNow: TextView = itemView.findViewById(R.id.channel_epg_now)
        val playingMark: TextView = itemView.findViewById(R.id.playing_mark)
        val favoriteIcon: ImageView = itemView.findViewById(R.id.favorite_icon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_marmot_channel, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains(PAYLOAD_STATE)) {
            bindState(holder, getItem(position), position)
            return
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    private fun bindState(holder: VH, item: Vod, position: Int) {
        val isPlaying = item.url == currentPlayingUrl
        holder.indexText.text = (position + 1).toString().padStart(2, '0')
        holder.playingMark.visibility = if (isPlaying) View.VISIBLE else View.GONE
        holder.favoriteIcon.visibility = if (item.favorite) View.VISIBLE else View.GONE
        holder.favoriteIcon.setImageResource(
            if (item.favorite) R.drawable.ic_marmot_favorite_filled
            else R.drawable.ic_marmot_favorite_border
        )
        val epg = EpgRepository.getCachedSnapshotNow(item.name)
        if (epg != null) {
            holder.epgNow.text = "${epg.current.start} ${epg.current.title}"
            holder.epgNow.visibility = View.VISIBLE
        } else {
            holder.epgNow.visibility = View.GONE
        }
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.name.text = item.name
        bindState(holder, item, position)

        holder.itemView.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) onChannelClick(getItem(pos))
        }

        holder.itemView.setOnKeyListener { _, keyCode, event ->
            val pos = holder.bindingAdapterPosition
            if (event.action != KeyEvent.ACTION_DOWN || pos == RecyclerView.NO_POSITION) {
                return@setOnKeyListener false
            }
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    val groupPos = groupAdapter?.currentSelected ?: 0
                    groupRecyclerView?.let { rv ->
                        val target = rv.layoutManager?.findViewByPosition(groupPos)
                        if (target != null) {
                            target.requestFocus()
                        } else {
                            rv.scrollToPosition(groupPos)
                            rv.post { rv.layoutManager?.findViewByPosition(groupPos)?.requestFocus() }
                        }
                    }
                    return@setOnKeyListener true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    val vod = getItem(pos)
                    vod.favorite = !vod.favorite
                    notifyItemChanged(pos, PAYLOAD_STATE)
                    onFavoriteToggle?.invoke(vod)
                    return@setOnKeyListener true
                }
            }
            false
        }
    }

    companion object {
        private const val PAYLOAD_STATE = "state"
        private val DIFF = object : DiffUtil.ItemCallback<Vod>() {
            override fun areItemsTheSame(o: Vod, n: Vod) = o.url == n.url
            override fun areContentsTheSame(o: Vod, n: Vod) = o.name == n.name && o.url == n.url && o.favorite == n.favorite
        }
    }
}
