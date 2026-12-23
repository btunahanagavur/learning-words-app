package com.kelimekarti.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class WordAdapter(
    private val onToggleLearned: (WordEntry, Boolean) -> Unit,
    private val onClick: (WordEntry) -> Unit,
    private val onLongClick: (WordEntry, View) -> Unit,
    private val onSpeak: (WordEntry) -> Unit
) : ListAdapter<WordEntry, WordAdapter.WordViewHolder>(DIFF) {

    fun itemAt(position: Int): WordEntry? = currentList.getOrNull(position)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WordViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_word, parent, false)
        return WordViewHolder(view)
    }

    override fun onBindViewHolder(holder: WordViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class WordViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvWord: TextView = itemView.findViewById(R.id.tvWord)
        private val tvLevelBadge: TextView = itemView.findViewById(R.id.tvLevelBadge)
        private val tvCountBadge: TextView = itemView.findViewById(R.id.tvCountBadge)
        private val btnSpeak: View = itemView.findViewById(R.id.btnSpeakItem)
        private val tvPhonetic: TextView = itemView.findViewById(R.id.tvPhonetic)
        private val tvTurkish: TextView = itemView.findViewById(R.id.tvTurkish)
        private val divider: View = itemView.findViewById(R.id.divider)
        private val tvExampleEn: TextView = itemView.findViewById(R.id.tvExampleEn)
        private val tvExampleTr: TextView = itemView.findViewById(R.id.tvExampleTr)
        private val tvNote: TextView = itemView.findViewById(R.id.tvNote)
        private val tvTags: TextView = itemView.findViewById(R.id.tvTags)
        private val cbLearned: CheckBox = itemView.findViewById(R.id.cbLearned)
        private val tvDue: TextView = itemView.findViewById(R.id.tvDue)

        fun bind(entry: WordEntry) {
            tvWord.text = entry.word
            tvTurkish.text = entry.turkish
            tvExampleEn.text = entry.exampleEn
            tvExampleTr.text = entry.exampleTr

            val hasExample = entry.exampleEn.isNotBlank()
            divider.visibility = if (hasExample) View.VISIBLE else View.GONE
            tvExampleEn.visibility = if (hasExample) View.VISIBLE else View.GONE
            tvExampleTr.visibility = if (entry.exampleTr.isNotBlank()) View.VISIBLE else View.GONE

            val meta = WordFormat.meta(entry)
            tvPhonetic.text = meta
            tvPhonetic.visibility = if (meta.isNotBlank()) View.VISIBLE else View.GONE

            tvLevelBadge.text = entry.level
            tvLevelBadge.visibility = if (entry.level.isNotBlank()) View.VISIBLE else View.GONE

            tvCountBadge.text = "${entry.lookupCount}x"
            tvCountBadge.visibility = if (entry.lookupCount > 1) View.VISIBLE else View.GONE

            val noteParts = mutableListOf<String>()
            if (entry.synonyms.isNotBlank()) noteParts.add("≈ ${entry.synonyms}")
            if (entry.note.isNotBlank()) noteParts.add("📝 ${entry.note}")
            tvNote.text = noteParts.joinToString("\n")
            tvNote.visibility = if (noteParts.isNotEmpty()) View.VISIBLE else View.GONE

            val tagList = entry.tagList()
            if (tagList.isNotEmpty()) {
                tvTags.text = "🏷️ ${tagList.joinToString(", ")}"
                tvTags.visibility = View.VISIBLE
            } else {
                tvTags.visibility = View.GONE
            }

            tvDue.text = Srs.dueLabel(entry)
            tvDue.setTextColor(
                itemView.context.getColor(if (entry.isDue) R.color.accent_primary else R.color.text_secondary)
            )

            cbLearned.setOnCheckedChangeListener(null)
            cbLearned.isChecked = entry.learned
            cbLearned.setOnCheckedChangeListener { _, isChecked -> onToggleLearned(entry, isChecked) }

            btnSpeak.setOnClickListener { onSpeak(entry) }
            itemView.setOnClickListener { onClick(entry) }
            itemView.setOnLongClickListener {
                onLongClick(entry, it)
                true
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<WordEntry>() {
            override fun areItemsTheSame(oldItem: WordEntry, newItem: WordEntry) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: WordEntry, newItem: WordEntry) = oldItem == newItem
        }
    }
}
