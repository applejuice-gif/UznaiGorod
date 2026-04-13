package com.example.uznaigorod

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AchievementAdapter(
    private val items: List<Achievement>
) : RecyclerView.Adapter<AchievementAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val container: LinearLayout = view.findViewById(R.id.container)
        val title: TextView = view.findViewById(R.id.title)
        val description: TextView = view.findViewById(R.id.description)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_achievement, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.title.text = item.title
        holder.description.text = item.description

        if (item.isUnlocked) {  // ← было item.completed
            holder.container.setBackgroundColor(Color.parseColor("#8DD37E"))
            holder.title.setTextColor(Color.WHITE)
            holder.description.setTextColor(Color.WHITE)
        } else {
            holder.container.setBackgroundColor(Color.parseColor("#DADADA"))
            holder.title.setTextColor(Color.DKGRAY)
            holder.description.setTextColor(Color.DKGRAY)
        }
    }

    override fun getItemCount() = items.size
}
