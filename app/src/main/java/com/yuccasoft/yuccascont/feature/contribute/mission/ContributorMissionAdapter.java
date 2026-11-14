package com.yuccasoft.yuccascont.feature.contribute.mission;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yuccasoft.yuccascont.R;

import java.util.ArrayList;
import java.util.List;

public final class ContributorMissionAdapter
        extends RecyclerView.Adapter<ContributorMissionAdapter.MissionViewHolder> {
    private final List<ContributorMission> missions = new ArrayList<>();

    public void submitList(List<ContributorMission> newMissions) {
        missions.clear();
        if (newMissions != null) {
            missions.addAll(newMissions);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MissionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contributor_mission, parent, false);
        return new MissionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MissionViewHolder holder, int position) {
        ContributorMission mission = missions.get(position);
        String title = holder.itemView.getResources().getString(mission.getTitleResourceId());
        holder.title.setText(title);
        holder.icon.setImageResource(mission.getIconResourceId());
        holder.progress.setText(holder.itemView.getResources().getString(
                R.string.contributor_goal_progress, mission.getCompletedSteps(),
                mission.getTotalSteps()));
        holder.progress.setContentDescription(holder.itemView.getResources().getString(
                R.string.mission_progress_description, mission.getCompletedSteps(),
                mission.getTotalSteps()));
        holder.divider.setVisibility(position == missions.size() - 1 ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return missions.size();
    }

    public static final class MissionViewHolder extends RecyclerView.ViewHolder {
        private final ImageView icon;
        private final TextView title;
        private final TextView progress;
        private final View divider;

        private MissionViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.mission_icon);
            title = itemView.findViewById(R.id.mission_title);
            progress = itemView.findViewById(R.id.mission_progress);
            divider = itemView.findViewById(R.id.mission_divider);
        }
    }
}