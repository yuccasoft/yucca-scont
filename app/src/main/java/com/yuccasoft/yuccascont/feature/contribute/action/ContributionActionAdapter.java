package com.yuccasoft.yuccascont.feature.contribute.action;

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

public final class ContributionActionAdapter
        extends RecyclerView.Adapter<ContributionActionAdapter.ActionViewHolder> {
    public interface Listener {
        void onActionSelected(ContributionAction action);
    }

    private final Listener listener;
    private final List<ContributionAction> actions = new ArrayList<>();

    public ContributionActionAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<ContributionAction> newActions) {
        actions.clear();
        if (newActions != null) {
            actions.addAll(newActions);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ActionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contribution_action, parent, false);
        return new ActionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ActionViewHolder holder, int position) {
        ContributionAction action = actions.get(position);
        String title = holder.itemView.getResources().getString(action.getTitleResourceId());
        holder.title.setText(title);
        holder.icon.setImageResource(action.getIconResourceId());
        holder.itemView.setContentDescription(holder.itemView.getResources().getString(
                R.string.contribute_action_content_description, title));
        holder.itemView.setEnabled(action.isEnabled());
        holder.itemView.setAlpha(action.isEnabled() ? 1f : 0.5f);
        holder.itemView.setOnClickListener(action.isEnabled()
                ? ignored -> listener.onActionSelected(action) : null);
    }

    @Override
    public int getItemCount() {
        return actions.size();
    }

    public static final class ActionViewHolder extends RecyclerView.ViewHolder {
        private final ImageView icon;
        private final TextView title;

        private ActionViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.contribution_action_icon);
            title = itemView.findViewById(R.id.contribution_action_title);
        }
    }
}