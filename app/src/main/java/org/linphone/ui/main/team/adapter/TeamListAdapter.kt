/*
 * Gastecom - adaptador de la lista de la pestaña "Equipo".
 */
package org.linphone.ui.main.team.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.UiThread
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import org.linphone.R
import org.linphone.databinding.TeamListCellBinding
import org.linphone.ui.main.team.model.TeamMemberModel
import org.linphone.utils.Event

class TeamListAdapter : ListAdapter<TeamMemberModel, TeamListAdapter.TeamMemberViewHolder>(
    TeamMemberDiffCallback()
) {
    val memberCallClickedEvent: MutableLiveData<Event<TeamMemberModel>> by lazy {
        MutableLiveData<Event<TeamMemberModel>>()
    }

    val memberMessageClickedEvent: MutableLiveData<Event<TeamMemberModel>> by lazy {
        MutableLiveData<Event<TeamMemberModel>>()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TeamMemberViewHolder {
        val binding: TeamListCellBinding = DataBindingUtil.inflate(
            LayoutInflater.from(parent.context),
            R.layout.team_list_cell,
            parent,
            false
        )
        binding.lifecycleOwner = parent.findViewTreeLifecycleOwner()
        binding.setOnCallClickListener {
            binding.model?.let { memberCallClickedEvent.value = Event(it) }
        }
        binding.setOnMessageClickListener {
            binding.model?.let { memberMessageClickedEvent.value = Event(it) }
        }
        return TeamMemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TeamMemberViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TeamMemberViewHolder(
        val binding: TeamListCellBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        @UiThread
        fun bind(model: TeamMemberModel) {
            with(binding) {
                this.model = model
                executePendingBindings()
            }
        }
    }

    private class TeamMemberDiffCallback : DiffUtil.ItemCallback<TeamMemberModel>() {
        override fun areItemsTheSame(oldItem: TeamMemberModel, newItem: TeamMemberModel): Boolean {
            return oldItem.ext == newItem.ext
        }

        override fun areContentsTheSame(oldItem: TeamMemberModel, newItem: TeamMemberModel): Boolean {
            return oldItem.ext == newItem.ext && oldItem.displayName == newItem.displayName
        }
    }
}
